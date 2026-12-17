package com.tomclaw.appsend.screen.installed

import android.annotation.SuppressLint
import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.ViewFlipper
import androidx.annotation.DrawableRes
import androidx.appcompat.widget.SearchView
import androidx.appcompat.widget.Toolbar
import androidx.core.widget.ImageViewCompat
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.card.MaterialCardView
import com.google.android.material.color.MaterialColors
import com.google.android.material.snackbar.Snackbar
import com.jakewharton.rxrelay3.PublishRelay
import com.tomclaw.appsend.R
import com.tomclaw.appsend.screen.installed.adapter.app.AppItem
import com.tomclaw.appsend.util.adapter.SimpleRecyclerAdapter
import com.tomclaw.appsend.util.applyBottomInsets
import com.tomclaw.appsend.util.clicks
import com.tomclaw.appsend.util.hideWithAlphaAnimation
import com.tomclaw.appsend.util.showWithAlphaAnimation
import com.tomclaw.imageloader.util.fetch
import io.reactivex.rxjava3.core.Observable


interface InstalledView {

    fun showProgress()

    fun showContent()

    fun contentUpdated()

    fun contentUpdated(position: Int)

    fun showPlaceholder()

    fun showError()

    fun showExtractSuccess()

    fun showExtractError()

    fun showItemDialog(
        item: AppItem,
        subtitle: String,
        skipActionTitle: String?,
        unskipActionTitle: String?,
    )

    fun showOtherEditionDialog(item: AppItem, version: String)

    fun showSnackbar(text: String)

    fun showUpdateSkippedSnackbar(text: String, onUndo: () -> Unit)

    fun stopPullRefreshing()

    fun isPullRefreshing(): Boolean

    fun navigationClicks(): Observable<Unit>

    fun itemMenuClicks(): Observable<Pair<Int, AppItem>>

    fun searchTextChanged(): Observable<String>

    fun retryClicks(): Observable<Unit>

    fun refreshClicks(): Observable<Unit>

}

class InstalledViewImpl(
    private val view: View,
    private val preferences: InstalledPreferencesProvider,
    private val adapter: SimpleRecyclerAdapter
) : InstalledView {

    private val context = view.context
    private val toolbar: Toolbar = view.findViewById(R.id.toolbar)
    private val refresher: SwipeRefreshLayout = view.findViewById(R.id.swipe_refresh)
    private val flipper: ViewFlipper = view.findViewById(R.id.view_flipper)
    private val recycler: RecyclerView = view.findViewById(R.id.recycler)
    private val overlayProgress: View = view.findViewById(R.id.overlay_progress)
    private val error: TextView = view.findViewById(R.id.error_text)
    private val retryButton: View = view.findViewById(R.id.button_retry)

    private val navigationRelay = PublishRelay.create<Unit>()
    private val itemMenuRelay = PublishRelay.create<Pair<Int, AppItem>>()
    private val searchTextRelay = PublishRelay.create<String>()
    private val retryRelay = PublishRelay.create<Unit>()
    private val refreshRelay = PublishRelay.create<Unit>()

    init {
        toolbar.setTitle(R.string.nav_installed)
        toolbar.inflateMenu(R.menu.installed_menu)
        toolbar.setNavigationOnClickListener { navigationRelay.accept(Unit) }
        val searchItem: MenuItem = toolbar.menu.findItem(R.id.menu_search)
        val searchView: SearchView = searchItem.actionView as SearchView
        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String): Boolean {
                searchTextRelay.accept(query)
                return true
            }

            override fun onQueryTextChange(newText: String): Boolean {
                searchTextRelay.accept(newText)
                return true
            }
        })

        val orientation = RecyclerView.VERTICAL
        val layoutManager = LinearLayoutManager(view.context, orientation, false)
        adapter.setHasStableIds(true)
        recycler.adapter = adapter
        recycler.layoutManager = layoutManager
        recycler.itemAnimator = DefaultItemAnimator()
        recycler.itemAnimator?.changeDuration = DURATION_MEDIUM

        refresher.setOnRefreshListener { refreshRelay.accept(Unit) }

        retryButton.clicks(retryRelay)

        // Insets: the list keeps its last row clear of the
        // navigation bar while still scrolling underneath it.
        recycler.applyBottomInsets()
    }

    override fun showProgress() {
        refresher.isEnabled = false
        flipper.displayedChild = 0
        overlayProgress.showWithAlphaAnimation(animateFully = true)
    }

    override fun showContent() {
        refresher.isEnabled = true
        flipper.displayedChild = 0
        overlayProgress.hideWithAlphaAnimation(animateFully = false)
    }

    override fun showPlaceholder() {
        refresher.isRefreshing = false
        refresher.isEnabled = true
        flipper.displayedChild = 1
    }

    override fun showError() {
        refresher.isEnabled = true
        flipper.displayedChild = 2

        error.setText(R.string.load_files_error)
    }

    override fun showExtractSuccess() {
        showSnackbar(context.resources.getString(R.string.app_extract_success))
    }

    override fun showExtractError() {
        showSnackbar(context.resources.getString(R.string.app_extract_failed))
    }

    override fun showItemDialog(
        item: AppItem,
        subtitle: String,
        skipActionTitle: String?,
        unskipActionTitle: String?,
    ) {
        val bottomSheetDialog = BottomSheetDialog(context)
        val inflater = LayoutInflater.from(context)
        val sheetView = inflater.inflate(R.layout.bottom_sheet_installed_actions, null)
        sheetView.findViewById<View>(R.id.sheet_content).applyBottomInsets()

        val iconView: ImageView = sheetView.findViewById(R.id.sheet_app_icon)
        iconView.fetch(item.icon.orEmpty()) {
            centerCrop()
            placeholder(R.drawable.app_placeholder)
            onLoading { imageView ->
                imageView.scaleType = ImageView.ScaleType.CENTER_CROP
                imageView.setImageResource(R.drawable.app_placeholder)
            }
        }
        sheetView.findViewById<TextView>(R.id.sheet_app_title).text = item.title
        sheetView.findViewById<TextView>(R.id.sheet_app_subtitle).text = subtitle

        val updateGroup = listOfNotNull(
            skipActionTitle?.let {
                SheetAction(MENU_SKIP_UPDATE, it, R.drawable.ic_visibility_off)
            },
            unskipActionTitle?.let {
                SheetAction(MENU_UNSKIP_UPDATE, it, R.drawable.ic_visibility)
            },
            SheetAction(
                MENU_OTHER_EDITION,
                context.getString(R.string.other_edition_hint),
                R.drawable.ic_info,
            ).takeIf { item.otherEdition != null },
        )

        val primaryGroup = listOf(
            SheetAction(MENU_RUN, context.getString(R.string.run_app), R.drawable.ic_run),
            SheetAction(MENU_FIND_ON_STORE, context.getString(R.string.find_on_store), R.drawable.ic_store),
            SheetAction(MENU_FIND_ON_GP, context.getString(R.string.find_on_gp), R.drawable.ic_google_play),
        )

        val apkGroup = listOf(
            SheetAction(MENU_UPLOAD, context.getString(R.string.upload_apk), R.drawable.ic_cloud_upload),
            SheetAction(MENU_SHARE, context.getString(R.string.share_apk), R.drawable.ic_share),
            SheetAction(MENU_EXTRACT, context.getString(R.string.extract_apk), R.drawable.ic_floppy),
            SheetAction(MENU_BLUETOOTH, context.getString(R.string.bluetooth_apk), R.drawable.ic_bluetooth),
        )

        val systemGroup = listOf(
            SheetAction(MENU_PERMISSIONS, context.getString(R.string.required_permissions), R.drawable.ic_lock_open),
            SheetAction(MENU_DETAILS, context.getString(R.string.app_details), R.drawable.ic_settings),
        )

        val dangerGroup = listOf(
            SheetAction(
                MENU_REMOVE,
                context.getString(R.string.remove_app),
                R.drawable.ic_delete,
                destructive = true,
            ),
        )

        val groups = listOf(updateGroup, primaryGroup, apkGroup, systemGroup, dangerGroup)
            .filter { it.isNotEmpty() }

        val groupsContainer: LinearLayout = sheetView.findViewById(R.id.action_groups_container)
        val density = context.resources.displayMetrics.density
        val cardColor = MaterialColors.getColor(
            sheetView,
            com.google.android.material.R.attr.colorSurfaceContainerHigh,
        )
        val onSurfaceColor = MaterialColors.getColor(
            sheetView,
            com.google.android.material.R.attr.colorOnSurface,
        )
        val onSurfaceVariantColor = MaterialColors.getColor(
            sheetView,
            com.google.android.material.R.attr.colorOnSurfaceVariant,
        )
        val errorContainerColor = MaterialColors.getColor(
            sheetView,
            com.google.android.material.R.attr.colorErrorContainer,
        )
        val onErrorContainerColor = MaterialColors.getColor(
            sheetView,
            com.google.android.material.R.attr.colorOnErrorContainer,
        )
        val dividerColor = MaterialColors.getColor(
            sheetView,
            com.google.android.material.R.attr.colorOutlineVariant,
        )

        groups.forEachIndexed { groupIndex, actions ->
            val isDestructiveGroup = actions.all { it.destructive }
            val card = MaterialCardView(context).apply {
                radius = 20f * density
                cardElevation = 0f
                strokeWidth = 0
                setCardBackgroundColor(if (isDestructiveGroup) errorContainerColor else cardColor)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ).apply {
                    if (groupIndex < groups.lastIndex) {
                        bottomMargin = (10 * density).toInt()
                    }
                }
            }

            val groupColumn = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                )
            }

            actions.forEachIndexed { actionIndex, action ->
                val row = inflater.inflate(R.layout.item_sheet_grouped_action, groupColumn, false)
                val icon: ImageView = row.findViewById(R.id.action_icon)
                val title: TextView = row.findViewById(R.id.action_title)
                icon.setImageResource(action.iconRes)
                title.text = action.title

                val iconTint = if (action.destructive) onErrorContainerColor else onSurfaceVariantColor
                val textColor = if (action.destructive) onErrorContainerColor else onSurfaceColor
                ImageViewCompat.setImageTintList(icon, ColorStateList.valueOf(iconTint))
                title.setTextColor(textColor)

                row.setOnClickListener {
                    bottomSheetDialog.dismiss()
                    itemMenuRelay.accept(Pair(action.id, item))
                }
                groupColumn.addView(row)

                if (actionIndex < actions.lastIndex) {
                    val divider = View(context).apply {
                        alpha = 0.4f
                        setBackgroundColor(dividerColor)
                        layoutParams = LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            (1 * density).toInt().coerceAtLeast(1),
                        ).apply {
                            marginStart = (56 * density).toInt()
                            marginEnd = (16 * density).toInt()
                        }
                    }
                    groupColumn.addView(divider)
                }
            }

            card.addView(groupColumn)
            groupsContainer.addView(card)
        }

        bottomSheetDialog.behavior.skipCollapsed = true
        bottomSheetDialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        bottomSheetDialog.setContentView(sheetView)
        bottomSheetDialog.show()
    }

    override fun showOtherEditionDialog(item: AppItem, version: String) {
        val bottomSheetDialog = BottomSheetDialog(context)
        val sheetView = View.inflate(context, R.layout.bottom_sheet_other_edition, null)
        sheetView.findViewById<View>(R.id.sheet_content).applyBottomInsets()
        sheetView.findViewById<TextView>(R.id.other_edition_version).text = version
        sheetView.findViewById<View>(R.id.other_edition_open).setOnClickListener {
            bottomSheetDialog.dismiss()
            itemMenuRelay.accept(Pair(MENU_OPEN_OTHER_EDITION, item))
        }
        bottomSheetDialog.behavior.skipCollapsed = true
        bottomSheetDialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        bottomSheetDialog.setContentView(sheetView)
        bottomSheetDialog.show()
    }

    override fun showSnackbar(text: String) {
        Snackbar.make(recycler, text, Snackbar.LENGTH_SHORT).show()
    }

    override fun showUpdateSkippedSnackbar(text: String, onUndo: () -> Unit) {
        Snackbar.make(recycler, text, Snackbar.LENGTH_LONG)
            .setAction(R.string.undo) { onUndo() }
            .show()
    }

    @SuppressLint("NotifyDataSetChanged")
    override fun contentUpdated() {
        adapter.notifyDataSetChanged()
    }

    override fun contentUpdated(position: Int) {
        // With a payload the row rebinds in place: no cross-fade to another
        // holder, so the progress ring keeps animating instead of restarting.
        adapter.notifyItemChanged(position, PAYLOAD_STATE)
    }

    override fun stopPullRefreshing() {
        refresher.isRefreshing = false
    }

    override fun isPullRefreshing(): Boolean = refresher.isRefreshing

    override fun navigationClicks(): Observable<Unit> = navigationRelay

    override fun itemMenuClicks(): Observable<Pair<Int, AppItem>> = itemMenuRelay

    override fun searchTextChanged(): Observable<String> = searchTextRelay

    override fun retryClicks(): Observable<Unit> = retryRelay

    override fun refreshClicks(): Observable<Unit> = refreshRelay

}

private data class SheetAction(
    val id: Int,
    val title: String,
    @param:DrawableRes val iconRes: Int,
    val destructive: Boolean = false,
)

const val MENU_RUN = 1
const val MENU_SHARE = 2
const val MENU_EXTRACT = 3
const val MENU_UPLOAD = 4
const val MENU_BLUETOOTH = 5
const val MENU_FIND_ON_GP = 6
const val MENU_FIND_ON_STORE = 7
const val MENU_PERMISSIONS = 8
const val MENU_DETAILS = 9
const val MENU_REMOVE = 10
const val MENU_OTHER_EDITION = 11
const val MENU_OPEN_OTHER_EDITION = 12
const val MENU_SKIP_UPDATE = 13
const val MENU_UNSKIP_UPDATE = 14

private const val DURATION_MEDIUM = 300L

private const val PAYLOAD_STATE = "state"

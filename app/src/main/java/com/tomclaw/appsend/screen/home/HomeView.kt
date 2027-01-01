package com.tomclaw.appsend.screen.home

import android.view.MenuItem
import android.view.View
import android.widget.Button
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import androidx.annotation.OptIn
import androidx.appcompat.widget.Toolbar
import androidx.core.view.isVisible
import com.google.android.material.badge.BadgeDrawable
import com.google.android.material.badge.BadgeUtils
import com.google.android.material.badge.ExperimentalBadgeUtils
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.navigation.NavigationBarView
import com.google.android.material.navigationrail.NavigationRailView
import com.google.android.material.snackbar.Snackbar
import com.jakewharton.rxrelay3.PublishRelay
import com.tomclaw.appsend.R
import com.tomclaw.appsend.core.permissions.Capability
import com.tomclaw.appsend.core.permissions.CapabilityHintResolver
import com.tomclaw.appsend.util.applyBottomInsets
import com.tomclaw.appsend.util.applyBottomInsetsAsMargin
import com.tomclaw.appsend.util.applyBottomMarginForView
import com.tomclaw.appsend.util.applyHorizontalInsets
import com.tomclaw.appsend.util.clicks
import com.tomclaw.appsend.util.dismissOverflowPopupMenu
import com.tomclaw.appsend.util.hide
import com.tomclaw.appsend.util.show
import com.tomclaw.appsend.util.showOverflowPopupMenu
import io.reactivex.rxjava3.core.Observable

interface HomeView {

    fun showStoreToolbar()

    fun showFeedToolbar()

    fun showDiscussToolbar()

    fun showProfileToolbar()

    fun selectStoreTab()

    fun selectDiscussTab()

    fun selectProfileTab()

    fun showUnreadBadge(count: Int)

    fun showFeedBadge(count: Int)

    fun showModerationBadge(count: Int)

    fun showInstalledUpdatesBadge(count: Int)

    fun hideUnreadBadge()

    fun hideFeedBadge()

    fun hideModerationBadge()

    fun hideInstalledUpdatesBadge()

    fun showUpdateBlock()

    fun hideUpdateBlock()

    fun showUploadButton()

    fun showPostButton()

    fun showCreateChatButton()

    fun hideFabButtons()

    fun showStatusDialog(block: Boolean, title: String?, message: String)

    /**
     * Surface a denied global capability to the user. Implementations
     * should render the hint (resolved via CapabilityHintResolver) as a
     * Material 3 Snackbar near the active FAB so the cause is obvious
     * without blocking the screen.
     */
    fun showCapabilityDenied(
        capability: com.tomclaw.appsend.core.permissions.Capability,
    )

    fun storeClicks(): Observable<Unit>

    fun feedClicks(): Observable<Unit>

    fun discussClicks(): Observable<Unit>

    fun profileClicks(): Observable<Unit>

    fun uploadClicks(): Observable<Unit>

    fun postClicks(): Observable<Unit>

    fun createChatClicks(): Observable<Unit>

    fun updateClicks(): Observable<Unit>

    fun laterClicks(): Observable<Unit>

    fun searchClicks(): Observable<Unit>

    fun profileShareClicks(): Observable<Unit>

    fun installedClicks(): Observable<Unit>

    fun distroClicks(): Observable<Unit>

    fun settingsClicks(): Observable<Unit>

    fun aboutClicks(): Observable<Unit>

    fun exitAppClicks(): Observable<Unit>

    fun tabReselectClicks(): Observable<Unit>

}

class HomeViewImpl(view: View) : HomeView {

    private val context = view.context
    private val coordinator: View = view.findViewById(R.id.coordinator)
    private val toolbar: Toolbar = view.findViewById(R.id.toolbar)
    private val storeFilters: View = view.findViewById(R.id.store_filters)
    private val updateBlock: View = view.findViewById(R.id.update_block)
    private val frameLayout: View = view.findViewById(R.id.frame)
    private val root: View? = view.findViewById(R.id.root)
    private val bottomNavigation: BottomNavigationView? = view.findViewById(R.id.bottom_navigation)
    private val navRail: NavigationRailView? = view.findViewById(R.id.nav_rail)
    private val navigation: NavigationBarView = requireNotNull(bottomNavigation ?: navRail)
    private val uploadButton: FloatingActionButton = view.findViewById(R.id.fab_upload)
    private val postButton: FloatingActionButton = view.findViewById(R.id.fab_post)
    private val createChatButton: FloatingActionButton = view.findViewById(R.id.fab_create_chat)
    private val updateButton: Button = view.findViewById(R.id.update)
    private val laterButton: Button = view.findViewById(R.id.update_later)

    private var installedUpdatesBadge: BadgeDrawable? = null
    private var installedUpdatesCount: Int = 0
    private var currentToolbarMode: ToolbarMode = ToolbarMode.NONE

    private val storeRelay = PublishRelay.create<Unit>()
    private val feedRelay = PublishRelay.create<Unit>()
    private val discussRelay = PublishRelay.create<Unit>()
    private val profileRelay = PublishRelay.create<Unit>()
    private val uploadRelay = PublishRelay.create<Unit>()
    private val postRelay = PublishRelay.create<Unit>()
    private val createChatRelay = PublishRelay.create<Unit>()
    private val updateRelay = PublishRelay.create<Unit>()
    private val laterRelay = PublishRelay.create<Unit>()
    private val searchRelay = PublishRelay.create<Unit>()
    private val profileShareRelay = PublishRelay.create<Unit>()
    private val installedRelay = PublishRelay.create<Unit>()
    private val distroRelay = PublishRelay.create<Unit>()
    private val settingsRelay = PublishRelay.create<Unit>()
    private val aboutRelay = PublishRelay.create<Unit>()
    private val exitAppRelay = PublishRelay.create<Unit>()
    private val tabReselectRelay = PublishRelay.create<Unit>()

    init {
        toolbar.setOnMenuItemClickListener { item ->
            if (item.itemId == R.id.menu_more) {
                toolbar.showOverflowPopupMenu(
                    menuRes = R.menu.home_overflow_menu,
                    prepare = { menu ->
                        if (currentToolbarMode == ToolbarMode.STORE) {
                            menu.removeItem(R.id.menu_installed)
                        }
                    },
                    onItemClick = ::handleMenuItem,
                )
                true
            } else {
                handleMenuItem(item)
            }
        }

        navigation.setOnItemSelectedListener { item: MenuItem ->
            when (item.itemId) {
                R.id.nav_store -> storeRelay.accept(Unit)
                R.id.nav_feed -> feedRelay.accept(Unit)
                R.id.nav_discuss -> discussRelay.accept(Unit)
                R.id.nav_profile -> profileRelay.accept(Unit)
            }
            true
        }

        navigation.setOnItemReselectedListener { tabReselectRelay.accept(Unit) }

        uploadButton.clicks(uploadRelay)
        postButton.clicks(postRelay)
        createChatButton.clicks(createChatRelay)
        updateButton.clicks(updateRelay)
        laterButton.clicks(laterRelay)

        // Apply edge-to-edge insets. The top one belongs to the app bar,
        // which takes it as padding and so paints its own background —
        // lifted colour included — behind the status bar. Padding the
        // coordinator here instead would push the bar clear of the
        // status bar and apply the inset twice.
        root?.applyHorizontalInsets()
        bottomNavigation?.applyBottomInsets()
        bottomNavigation?.let { frameLayout.applyBottomMarginForView(it) }
        uploadButton.applyBottomInsetsAsMargin()
        postButton.applyBottomInsetsAsMargin()
        createChatButton.applyBottomInsetsAsMargin()
    }

    private fun handleMenuItem(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.menu_search -> searchRelay.accept(Unit)
            R.id.menu_share -> profileShareRelay.accept(Unit)
            R.id.menu_installed -> installedRelay.accept(Unit)
            R.id.menu_distro -> distroRelay.accept(Unit)
            R.id.menu_settings -> settingsRelay.accept(Unit)
            R.id.menu_about -> aboutRelay.accept(Unit)
            else -> return false
        }
        return true
    }

    override fun showStoreToolbar() {
        if (currentToolbarMode == ToolbarMode.STORE) return
        toolbar.dismissOverflowPopupMenu()
        detachInstalledUpdatesBadge()
        with(toolbar) {
            setTitle(R.string.tab_store)
            menu.clear()
            inflateMenu(R.menu.store_menu)
            invalidateMenu()
        }
        currentToolbarMode = ToolbarMode.STORE
        syncInstalledUpdatesBadge()
        // Filters are part of the store's chrome, so they come and go
        // with its title and menu. The store screen owns what they do;
        // the app bar only owns where they sit.
        storeFilters.isVisible = true
    }

    override fun showFeedToolbar() {
        if (currentToolbarMode == ToolbarMode.FEED) return
        toolbar.dismissOverflowPopupMenu()
        detachInstalledUpdatesBadge()
        currentToolbarMode = ToolbarMode.FEED
        with(toolbar) {
            setTitle(R.string.tab_feed)
            menu.clear()
            inflateMenu(R.menu.home_menu)
            invalidateMenu()
        }
        storeFilters.isVisible = false
    }

    override fun showDiscussToolbar() {
        if (currentToolbarMode == ToolbarMode.DISCUSS) return
        toolbar.dismissOverflowPopupMenu()
        detachInstalledUpdatesBadge()
        currentToolbarMode = ToolbarMode.DISCUSS
        with(toolbar) {
            setTitle(R.string.tab_discuss)
            menu.clear()
            inflateMenu(R.menu.home_menu)
            invalidateMenu()
        }
        storeFilters.isVisible = false
    }

    override fun showProfileToolbar() {
        if (currentToolbarMode == ToolbarMode.PROFILE) return
        toolbar.dismissOverflowPopupMenu()
        detachInstalledUpdatesBadge()
        currentToolbarMode = ToolbarMode.PROFILE
        with(toolbar) {
            setTitle(R.string.tab_profile)
            menu.clear()
            inflateMenu(R.menu.user_menu)
            invalidateMenu()
        }
        storeFilters.isVisible = false
    }

    override fun selectStoreTab() {
        navigation.selectedItemId = R.id.nav_store
    }

    override fun selectDiscussTab() {
        navigation.selectedItemId = R.id.nav_discuss
    }

    override fun selectProfileTab() {
        navigation.selectedItemId = R.id.nav_profile
    }

    override fun showUnreadBadge(count: Int) {
        navigation.getOrCreateBadge(R.id.nav_discuss).apply {
            number = count
            isVisible = true
        }
    }

    override fun showFeedBadge(count: Int) {
        navigation.getOrCreateBadge(R.id.nav_feed).apply {
            number = count
            isVisible = true
        }
    }

    override fun showModerationBadge(count: Int) {
        navigation.getOrCreateBadge(R.id.nav_profile).apply {
            number = count
            isVisible = true
        }
    }

    override fun showInstalledUpdatesBadge(count: Int) {
        installedUpdatesCount = count
        syncInstalledUpdatesBadge()
    }

    override fun hideUnreadBadge() {
        navigation.getBadge(R.id.nav_discuss)?.apply {
            clearNumber()
            isVisible = false
        }
    }

    override fun hideFeedBadge() {
        navigation.getBadge(R.id.nav_feed)?.apply {
            clearNumber()
            isVisible = false
        }
    }

    override fun hideModerationBadge() {
        navigation.getBadge(R.id.nav_profile)?.apply {
            clearNumber()
            isVisible = false
        }
    }

    override fun hideInstalledUpdatesBadge() {
        installedUpdatesCount = 0
        syncInstalledUpdatesBadge()
    }

    @OptIn(ExperimentalBadgeUtils::class)
    private fun syncInstalledUpdatesBadge() {
        if (installedUpdatesCount > 0) {
            val badge = installedUpdatesBadge ?: BadgeDrawable.create(context).also {
                installedUpdatesBadge = it
            }
            badge.number = installedUpdatesCount
            badge.isVisible = true
            if (currentToolbarMode == ToolbarMode.STORE) {
                BadgeUtils.attachBadgeDrawable(badge, toolbar, R.id.menu_installed)
            }
        } else {
            installedUpdatesBadge?.apply {
                clearNumber()
                isVisible = false
            }
            detachInstalledUpdatesBadge()
        }
    }

    @OptIn(ExperimentalBadgeUtils::class)
    private fun detachInstalledUpdatesBadge() {
        installedUpdatesBadge?.let { badge ->
            BadgeUtils.detachBadgeDrawable(badge, toolbar, R.id.menu_installed)
        }
    }

    override fun showUpdateBlock() {
        updateBlock.show()
    }

    override fun hideUpdateBlock() {
        updateBlock.hide()
    }

    override fun showUploadButton() {
        uploadButton.show()
    }

    override fun showPostButton() {
        postButton.show()
    }

    override fun showCreateChatButton() {
        createChatButton.show()
    }

    override fun hideFabButtons() {
        uploadButton.hide()
        postButton.hide()
        createChatButton.hide()
    }

    override fun showStatusDialog(block: Boolean, title: String?, message: String) {
        MaterialAlertDialogBuilder(context)
            .setTitle(title)
            .setMessage(message)
            .setCancelable(!block)
            .setPositiveButton(R.string.ok) { _, _ ->
                if (block) {
                    exitAppRelay.accept(Unit)
                }
            }
            .show()
    }

    override fun showCapabilityDenied(capability: Capability) {
        val text = CapabilityHintResolver(context.resources).resolveText(capability)
        // Anchor on the bottom navigation so the Snackbar floats above
        // it (rather than overlaying it) and the FAB does not jump
        // upward via the default Snackbar/FAB CoordinatorLayout
        // behaviour. Material 3 Expressive Snackbar guideline.
        Snackbar.make(coordinator, text, Snackbar.LENGTH_LONG)
            .setAnchorView(navigation)
            .show()
    }

    override fun storeClicks(): Observable<Unit> = storeRelay

    override fun feedClicks(): Observable<Unit> = feedRelay

    override fun discussClicks(): Observable<Unit> = discussRelay

    override fun profileClicks(): Observable<Unit> = profileRelay

    override fun uploadClicks(): Observable<Unit> = uploadRelay

    override fun postClicks(): Observable<Unit> = postRelay

    override fun createChatClicks(): Observable<Unit> = createChatRelay

    override fun updateClicks(): Observable<Unit> = updateRelay

    override fun laterClicks(): Observable<Unit> = laterRelay

    override fun searchClicks(): Observable<Unit> = searchRelay

    override fun profileShareClicks(): Observable<Unit> = profileShareRelay

    override fun installedClicks(): Observable<Unit> = installedRelay

    override fun distroClicks(): Observable<Unit> = distroRelay

    override fun settingsClicks(): Observable<Unit> = settingsRelay

    override fun aboutClicks(): Observable<Unit> = aboutRelay

    override fun exitAppClicks(): Observable<Unit> = exitAppRelay

    override fun tabReselectClicks(): Observable<Unit> = tabReselectRelay

}

private enum class ToolbarMode {
    NONE,
    STORE,
    FEED,
    DISCUSS,
    PROFILE,
}

package com.tomclaw.appsend.screen.ratings.adapter.rating

import android.graphics.Rect
import android.graphics.Typeface
import android.view.TouchDelegate
import android.view.View
import android.widget.RatingBar
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.color.MaterialColors
import com.tomclaw.appsend.R
import com.tomclaw.appsend.dto.BadgeMark
import com.tomclaw.appsend.dto.UserIcon
import com.tomclaw.appsend.screen.ratings.RatingsPreferencesProvider
import com.tomclaw.appsend.util.ActionItem
import com.tomclaw.appsend.util.ActionsAdapter
import com.tomclaw.appsend.util.adapter.BaseItemViewHolder
import com.tomclaw.appsend.util.adapter.ItemView
import com.tomclaw.appsend.util.bind
import com.tomclaw.appsend.util.hide
import com.tomclaw.appsend.util.show
import com.tomclaw.appsend.view.UserIconView
import com.tomclaw.appsend.view.UserIconViewImpl

interface RatingItemView : ItemView {

    fun setUserIcon(userIcon: UserIcon)

    fun setUserBadge(badge: BadgeMark?)

    fun setUserName(name: String)

    fun setRating(value: Float)

    fun setDate(date: String)

    fun setVersion(version: String?, clickable: Boolean)

    fun setComment(text: String?)

    fun showRatingMenu(openVersionTitle: String?, canDelete: Boolean)

    fun hideRatingMenu()

    fun showProgress()

    fun hideProgress()

    fun setOnProfileClickListener(listener: (() -> Unit)?)

    fun setOnVersionClickListener(listener: (() -> Unit)?)

    fun setOnDeleteClickListener(listener: (() -> Unit)?)

}

class RatingItemViewHolder(
    private val view: View,
    private val preferences: RatingsPreferencesProvider,
) : BaseItemViewHolder(view), RatingItemView {

    private val context = view.context
    private val memberIcon: View = view.findViewById(R.id.member_icon)
    private val userIconView: UserIconView = UserIconViewImpl(memberIcon)
    private val userNameView: TextView = view.findViewById(R.id.user_name)
    private val ratingView: RatingBar = view.findViewById(R.id.rating_view)
    private val metaRow: View = view.findViewById(R.id.rating_meta_row)
    private val dateView: TextView = view.findViewById(R.id.date_view)
    private val versionView: TextView = view.findViewById(R.id.version_view)
    private val commentView: TextView = view.findViewById(R.id.comment_view)
    private val menuView: View = view.findViewById(R.id.rating_menu)
    private val progress: View = view.findViewById(R.id.item_progress)

    private var profileClickListener: (() -> Unit)? = null
    private var versionClickListener: (() -> Unit)? = null
    private var deleteClickListener: (() -> Unit)? = null
    private var menuOpenVersionTitle: String? = null
    private var menuCanDelete: Boolean = false

    private val density = context.resources.displayMetrics.density

    init {
        memberIcon.setOnClickListener { profileClickListener?.invoke() }
        userNameView.setOnClickListener { profileClickListener?.invoke() }
        versionView.setOnClickListener { versionClickListener?.invoke() }
        menuView.setOnClickListener {
            showRatingDialog()
        }
    }

    override fun setUserIcon(userIcon: UserIcon) {
        userIconView.bind(userIcon)
    }

    override fun setUserBadge(badge: BadgeMark?) {
        userIconView.bindBadge(badge)
    }

    override fun setUserName(name: String) {
        userNameView.bind(name)
    }

    override fun setRating(value: Float) {
        ratingView.rating = value
    }

    override fun setDate(date: String) {
        dateView.bind(date)
    }

    override fun setVersion(version: String?, clickable: Boolean) {
        if (version.isNullOrEmpty()) {
            versionView.hide()
            versionView.isClickable = false
            metaRow.touchDelegate = null
            return
        }
        versionView.show()
        if (clickable) {
            val hPad = (7 * density).toInt()
            val vPad = (1 * density).toInt()
            versionView.text = version
            versionView.setPadding(hPad, vPad, hPad, vPad)
            versionView.setBackgroundResource(R.drawable.bg_review_version_clickable)
            versionView.setTextColor(
                MaterialColors.getColor(versionView, com.google.android.material.R.attr.colorOnPrimaryContainer)
            )
            versionView.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD)
            versionView.isClickable = true
            metaRow.post {
                val bounds = Rect()
                versionView.getHitRect(bounds)
                val slop = (12 * density).toInt()
                bounds.inset(-slop, -slop)
                metaRow.touchDelegate = TouchDelegate(bounds, versionView)
            }
        } else {
            versionView.text = context.getString(R.string.review_version_plain, version)
            versionView.setPadding(0, 0, 0, 0)
            versionView.background = null
            versionView.setTextColor(
                MaterialColors.getColor(versionView, R.attr.text_secondary_color)
            )
            versionView.setTypeface(Typeface.SANS_SERIF, Typeface.NORMAL)
            versionView.isClickable = false
            metaRow.touchDelegate = null
        }
    }

    override fun setComment(text: String?) {
        commentView.bind(text)
    }

    override fun showRatingMenu(openVersionTitle: String?, canDelete: Boolean) {
        menuOpenVersionTitle = openVersionTitle
        menuCanDelete = canDelete
        menuView.show()
    }

    override fun hideRatingMenu() {
        menuOpenVersionTitle = null
        menuCanDelete = false
        menuView.hide()
    }

    override fun showProgress() {
        progress.show()
    }

    override fun hideProgress() {
        progress.hide()
    }

    private fun showRatingDialog() {
        val bottomSheetDialog = BottomSheetDialog(context)
        val sheetView = View.inflate(context, R.layout.bottom_sheet_actions, null)
        val actionsRecycler: RecyclerView = sheetView.findViewById(R.id.actions_recycler)

        val actions = listOfNotNull(
            menuOpenVersionTitle?.let {
                ActionItem(MENU_OPEN_VERSION, it, R.drawable.ic_store)
            },
            ActionItem(MENU_PROFILE, context.getString(R.string.profile), R.drawable.ic_account),
            ActionItem(MENU_DELETE, context.getString(R.string.delete), R.drawable.ic_delete)
                .takeIf { menuCanDelete },
        )

        val actionsAdapter = ActionsAdapter(actions) { actionId ->
            bottomSheetDialog.dismiss()
            when (actionId) {
                MENU_OPEN_VERSION -> versionClickListener?.invoke()
                MENU_PROFILE -> profileClickListener?.invoke()
                MENU_DELETE -> deleteClickListener?.invoke()
            }
        }

        actionsRecycler.layoutManager = LinearLayoutManager(context)
        actionsRecycler.adapter = actionsAdapter

        bottomSheetDialog.setContentView(sheetView)
        bottomSheetDialog.show()
    }

    override fun setOnProfileClickListener(listener: (() -> Unit)?) {
        this.profileClickListener = listener
    }

    override fun setOnVersionClickListener(listener: (() -> Unit)?) {
        this.versionClickListener = listener
    }

    override fun setOnDeleteClickListener(listener: (() -> Unit)?) {
        this.deleteClickListener = listener
    }

    override fun onUnbind() {
        this.profileClickListener = null
        this.versionClickListener = null
        this.deleteClickListener = null
        this.menuOpenVersionTitle = null
        this.menuCanDelete = false
        this.metaRow.touchDelegate = null
    }

}

private const val MENU_PROFILE = 1
private const val MENU_DELETE = 2
private const val MENU_OPEN_VERSION = 3

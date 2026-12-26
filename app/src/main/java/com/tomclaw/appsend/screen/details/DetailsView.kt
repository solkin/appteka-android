package com.tomclaw.appsend.screen.details

import android.annotation.SuppressLint
import android.app.Dialog
import android.content.Context
import android.text.TextUtils
import android.text.method.ScrollingMovementMethod
import android.view.LayoutInflater
import android.view.MenuItem
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.widget.Toolbar
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.doOnPreDraw
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.LinearSmoothScroller
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.tomclaw.appsend.util.adapter.SimpleRecyclerAdapter
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.progressindicator.LinearProgressIndicator
import com.google.android.material.snackbar.Snackbar
import com.jakewharton.rxrelay3.PublishRelay
import com.tomclaw.appsend.R
import com.tomclaw.appsend.core.permissions.Capability
import com.tomclaw.appsend.core.permissions.CapabilityHintResolver
import com.tomclaw.appsend.screen.details.adapter.play.PlaySecurityStatus
import com.tomclaw.appsend.dto.RejectionReason
import com.tomclaw.appsend.uikit.reasons.ReasonsAdapter
import com.tomclaw.appsend.util.applyBottomInsets
import com.tomclaw.appsend.util.dismissOverflowPopupMenu
import com.tomclaw.appsend.util.hide
import com.tomclaw.appsend.util.hideWithAlphaAnimation
import com.tomclaw.appsend.util.show
import com.tomclaw.appsend.util.showOverflowPopupMenu
import com.tomclaw.appsend.util.showWithAlphaAnimation
import io.reactivex.rxjava3.core.Observable

interface DetailsView {

    fun showProgress()

    fun showContent()

    fun contentUpdated()

    fun scrollToPosition(position: Int)

    fun showVersionsDialog(entries: List<VersionsEntry>)

    fun showSecurityInfoDialog(status: PlaySecurityStatus, score: Int?)

    fun showDownloadsInfoDialog(info: DownloadsInfoDialogData)

    fun showDeclineReasonDialog(reasons: List<RejectionReason>)

    fun showDeclineCommentDialog(reason: RejectionReason)

    fun showAIReview(decision: Int, title: String, reasonText: String?)

    fun hideAIReview()

    fun showSnackbar(text: String)

    fun showMenu(
        isFavorite: Boolean,
        canEdit: Boolean,
        canUploadVersion: Boolean = false,
        canUnlink: Boolean,
        canUnpublish: Boolean,
        canDelete: Boolean,
        installExistingTitle: String?
    )

    fun hideMenu()

    fun showModeration()

    fun showError()

    fun hideError()

    fun showNotFound()

    fun hideNotFound()

    fun showUnauthorizedError()

    /**
     * Surface a capability-denied response (server rejected the
     * action because of an ACL/ownership/role check). Routed through
     * the same hint resolver as proactive UI.
     */
    fun showCapabilityDenied(capability: Capability)

    fun showDeletionDialog()

    fun showUnpublishDialog()

    fun showSecurityWarningDialog(title: String, message: String, downloadButton: String)

    fun showAbiWarningDialog(title: String, message: String, downloadButton: String)

    /**
     * Installing that needs the installed app removed first: an older
     * version, or another edition, which offers no [installOverButton].
     */
    fun showReplaceDialog(
        title: String,
        message: String,
        removeButton: String,
        installOverButton: String?
    )

    fun navigationClicks(): Observable<Unit>

    fun swipeRefresh(): Observable<Unit>

    fun shareClicks(): Observable<Unit>

    fun editClicks(): Observable<Unit>

    fun uploadVersionClicks(): Observable<Unit>

    fun unpublishClicks(): Observable<Unit>

    fun unpublishConfirmClicks(): Observable<Unit>

    fun unlinkClicks(): Observable<Unit>

    fun deleteClicks(): Observable<Boolean>

    fun abuseClicks(): Observable<Unit>

    fun retryClicks(): Observable<Unit>

    fun versionClicks(): Observable<VersionItem>

    fun moderationClicks(): Observable<Boolean>

    fun reasonPicked(): Observable<RejectionReason>

    fun declineConfirmed(): Observable<DeclineSubmission>

    fun favoriteClicks(): Observable<Boolean>

    fun loginClicks(): Observable<Unit>

    fun installExistingClicks(): Observable<Unit>

    fun replaceConfirmClicks(): Observable<Boolean>

    fun securityDownloadConfirmClicks(): Observable<Unit>

    fun abiDownloadConfirmClicks(): Observable<Unit>

    fun onDismiss()

}

/** A row of the versions sheet. */
sealed interface VersionsEntry

data class EditionHeader(
    val title: String,
    val summary: String,
    val installed: Boolean,
) : VersionsEntry

data class DownloadsShareItem(
    val label: String,
    val valueText: String,
    val percent: Int,
)

data class DownloadsInfoDialogData(
    val editionDownloads: String,
    val buildLabel: String,
    val buildDownloads: String,
    val shares: List<DownloadsShareItem> = emptyList(),
)

data class VersionItem(
    val versionId: Int,
    val appId: String,
    val title: String,
    val downloads: String,
    val compatible: Boolean,
    val newer: Boolean,
) : VersionsEntry

// Confirmed decline payload emitted from the reason picker bottom sheet.
data class DeclineSubmission(
    val reasonCode: Int,
    val reasonComment: String?,
)

class DetailsViewImpl(
    private val context: Context,
    view: View,
    private val preferences: DetailsPreferencesProvider,
    private val adapter: SimpleRecyclerAdapter
) : DetailsView {

    private val toolbar: Toolbar = view.findViewById(R.id.toolbar)
    private val swipeRefresh: SwipeRefreshLayout = view.findViewById(R.id.swipe_refresh)
    private val recycler: RecyclerView = view.findViewById(R.id.recycler)
    private val error: View = view.findViewById(R.id.error)
    private val notFound: View = view.findViewById(R.id.not_found)
    private val moderation: View = view.findViewById(R.id.moderation_container)
    private val approveButton: View = view.findViewById(R.id.button_approve)
    private val denyButton: View = view.findViewById(R.id.button_deny)
    private val aiReviewCard: View = view.findViewById(R.id.ai_review_card)
    private val aiReviewIcon: ImageView = view.findViewById(R.id.ai_review_icon)
    private val aiReviewTitle: TextView = view.findViewById(R.id.ai_review_title)
    private val aiReviewReason: TextView = view.findViewById(R.id.ai_review_reason)
    private val aiReviewChevron: ImageView = view.findViewById(R.id.ai_review_chevron)
    private val blockingProgress: View = view.findViewById(R.id.blocking_progress)
    private val retryButton: View = view.findViewById(R.id.retry_button)

    private val navigationRelay = PublishRelay.create<Unit>()
    private val refreshRelay = PublishRelay.create<Unit>()
    private val shareRelay = PublishRelay.create<Unit>()
    private val editRelay = PublishRelay.create<Unit>()
    private val uploadVersionRelay = PublishRelay.create<Unit>()
    private val unpublishRelay = PublishRelay.create<Unit>()
    private val unpublishConfirmRelay = PublishRelay.create<Unit>()
    private val unlinkRelay = PublishRelay.create<Unit>()
    private val deleteRelay = PublishRelay.create<Boolean>()
    private val abuseRelay = PublishRelay.create<Unit>()
    private val retryRelay = PublishRelay.create<Unit>()
    private val versionRelay = PublishRelay.create<VersionItem>()
    private val moderationRelay = PublishRelay.create<Boolean>()
    private val reasonPickedRelay = PublishRelay.create<RejectionReason>()
    private val declineSubmissionRelay = PublishRelay.create<DeclineSubmission>()
    private val favoriteRelay = PublishRelay.create<Boolean>()
    private val loginRelay = PublishRelay.create<Unit>()
    private val securityDownloadConfirmRelay = PublishRelay.create<Unit>()
    private val abiDownloadConfirmRelay = PublishRelay.create<Unit>()
    private val installExistingRelay = PublishRelay.create<Unit>()
    private val replaceConfirmRelay = PublishRelay.create<Boolean>()

    private val layoutManager: LinearLayoutManager

    private var dialog: Dialog? = null

    private var aiReviewExpanded: Boolean = false

    private var aiReviewReasonText: String? = null

    private var overflowState: DetailsOverflowState? = null

    init {
        toolbar.setNavigationOnClickListener { navigationRelay.accept(Unit) }
        toolbar.setOnMenuItemClickListener { item ->
            if (item.itemId == R.id.menu_more) {
                showOverflowMenu()
                true
            } else {
                handleMenuItem(item)
            }
        }

        swipeRefresh.setOnRefreshListener {
            refreshRelay.accept(Unit)
        }

        approveButton.setOnClickListener {
            moderationRelay.accept(true)
        }
        denyButton.setOnClickListener {
            moderationRelay.accept(false)
        }
        aiReviewCard.setOnClickListener { setAIReviewExpanded(!aiReviewExpanded) }

        retryButton.setOnClickListener { retryRelay.accept(Unit) }

        val orientation = RecyclerView.VERTICAL
        layoutManager = LinearLayoutManager(view.context, orientation, false)
        adapter.setHasStableIds(true)
        recycler.adapter = adapter
        recycler.layoutManager = layoutManager
        recycler.itemAnimator = DefaultItemAnimator()
        recycler.itemAnimator?.changeDuration = DURATION_MEDIUM

        // Insets: content keeps clear of the navigation bar while still
        // scrolling underneath it. In moderation the bar stands on that
        // edge instead and takes the inset itself, so the same padding
        // on the list would only add an empty strip above the bar.
        ViewCompat.setOnApplyWindowInsetsListener(recycler) { v, windowInsets ->
            val insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.updatePadding(bottom = if (moderation.isVisible) 0 else insets.bottom)
            windowInsets
        }
        moderation.applyBottomInsets()
    }

    override fun showProgress() {
        blockingProgress.showWithAlphaAnimation(animateFully = true)
    }

    override fun showContent() {
        blockingProgress.hideWithAlphaAnimation(animateFully = false)
        swipeRefresh.isRefreshing = false
    }

    @SuppressLint("NotifyDataSetChanged")
    override fun contentUpdated() {
        adapter.notifyDataSetChanged()
    }

    override fun scrollToPosition(position: Int) {
        // Snapping to the top rather than merely making the block visible:
        // the caller is answering "show me this", not "scroll a bit".
        val scroller = object : LinearSmoothScroller(context) {
            override fun getVerticalSnapPreference() = SNAP_TO_START
        }
        scroller.targetPosition = position
        layoutManager.startSmoothScroll(scroller)
    }

    override fun showVersionsDialog(entries: List<VersionsEntry>) {
        val bottomSheetDialog = BottomSheetDialog(context)
        val sheetView = View.inflate(context, R.layout.bottom_sheet_versions, null)
        val versionsRecycler: RecyclerView = sheetView.findViewById(R.id.versions_recycler)

        versionsRecycler.layoutManager = LinearLayoutManager(context)
        versionsRecycler.adapter = VersionsAdapter(entries) { item ->
            bottomSheetDialog.dismiss()
            versionRelay.accept(item)
        }

        bottomSheetDialog.setContentView(sheetView)
        bottomSheetDialog.show()
    }

    override fun showSecurityInfoDialog(status: PlaySecurityStatus, score: Int?) {
        val isScanning = status == PlaySecurityStatus.SCANNING

        val (statusText, statusIcon, statusColor) = when (status) {
            PlaySecurityStatus.SCANNING -> Triple(
                context.getString(R.string.security_info_scanning),
                R.drawable.ic_timer_sand,
                R.color.block_info_color
            )
            PlaySecurityStatus.SAFE -> Triple(
                context.getString(R.string.security_info_safe),
                R.drawable.ic_verified,
                R.color.block_success_color
            )
            PlaySecurityStatus.SUSPICIOUS -> Triple(
                context.getString(R.string.security_info_suspicious),
                R.drawable.ic_warning,
                R.color.block_warning_color
            )
            PlaySecurityStatus.MALWARE -> Triple(
                context.getString(R.string.security_info_malware),
                R.drawable.ic_virus,
                R.color.block_error_color
            )
            else -> Triple(
                context.getString(R.string.security_info_unknown),
                R.drawable.ic_security,
                R.color.block_warning_color
            )
        }

        val bottomSheet = BottomSheetDialog(context)
        val sheetView = android.view.LayoutInflater.from(context)
            .inflate(R.layout.bottom_sheet_security_info, null)

        val statusIconView = sheetView.findViewById<android.widget.ImageView>(R.id.security_status_icon)
        val statusTextView = sheetView.findViewById<android.widget.TextView>(R.id.security_status_text)
        val scoreRow = sheetView.findViewById<View>(R.id.security_score_row)
        val scoreTextView = sheetView.findViewById<android.widget.TextView>(R.id.security_score_text)
        val toolsRow = sheetView.findViewById<View>(R.id.security_tools_row)
        val toolsTextView = sheetView.findViewById<android.widget.TextView>(R.id.security_tools_text)

        statusIconView.setImageResource(statusIcon)
        statusIconView.setColorFilter(ContextCompat.getColor(context, statusColor))
        statusTextView.text = statusText

        if (isScanning) {
            scoreRow.visibility = View.VISIBLE
            scoreTextView.text = context.getString(R.string.security_info_scanning_duration)
            toolsRow.visibility = View.GONE
        } else {
            score?.let {
                scoreRow.visibility = View.VISIBLE
                scoreTextView.text = context.getString(R.string.security_info_score, it)
            } ?: run {
                scoreRow.visibility = View.GONE
            }
            toolsRow.visibility = View.VISIBLE
            toolsTextView.text = context.getString(R.string.security_info_tools)
        }

        bottomSheet.setContentView(sheetView)
        bottomSheet.show()
    }

    override fun showDownloadsInfoDialog(info: DownloadsInfoDialogData) {
        dialog?.dismiss()
        val bottomSheet = BottomSheetDialog(context)
        val inflater = LayoutInflater.from(context)
        val sheetView = inflater.inflate(R.layout.bottom_sheet_downloads_info, null)

        val sharesContainer = sheetView.findViewById<LinearLayout>(R.id.shares_container)
        val editionCountView = sheetView.findViewById<TextView>(R.id.edition_downloads_count)
        val buildLabelView = sheetView.findViewById<TextView>(R.id.build_downloads_label)
        val buildCountView = sheetView.findViewById<TextView>(R.id.build_downloads_count)

        if (info.shares.isNotEmpty()) {
            sharesContainer.isVisible = true
            val gap = (8 * context.resources.displayMetrics.density).toInt()
            info.shares.forEachIndexed { index, share ->
                val shareView = inflater.inflate(R.layout.item_downloads_share, sharesContainer, false)
                if (index > 0) {
                    (shareView.layoutParams as? LinearLayout.LayoutParams)?.topMargin = gap
                }
                shareView.findViewById<TextView>(R.id.share_label).text = share.label
                shareView.findViewById<TextView>(R.id.share_value).text = share.valueText
                shareView.findViewById<LinearProgressIndicator>(R.id.share_progress).progress =
                    share.percent.coerceIn(0, 100)
                sharesContainer.addView(shareView)
            }
        }

        editionCountView.text = info.editionDownloads
        buildLabelView.text = info.buildLabel
        buildCountView.text = info.buildDownloads

        bottomSheet.setContentView(sheetView)
        dialog = bottomSheet
        bottomSheet.show()
    }

    override fun showDeclineReasonDialog(reasons: List<RejectionReason>) {
        val sheet = BottomSheetDialog(context)
        val sheetView = android.view.LayoutInflater
            .from(context)
            .inflate(R.layout.bottom_sheet_reasons, null)

        val list = sheetView.findViewById<RecyclerView>(R.id.reasons_list)
        list.layoutManager = LinearLayoutManager(context)
        list.adapter = ReasonsAdapter(reasons) { reason ->
            sheet.dismiss()
            // We only signal the pick — whether a second step
            // (comment entry) is needed is a presenter decision based
            // on reason.requiresComment.
            reasonPickedRelay.accept(reason)
        }

        sheet.setContentView(sheetView)
        sheet.show()
    }

    override fun showDeclineCommentDialog(reason: RejectionReason) {
        val sheet = BottomSheetDialog(context)
        val sheetView = android.view.LayoutInflater
            .from(context)
            .inflate(R.layout.bottom_sheet_decline_comment, null)

        val reasonText = sheetView
            .findViewById<TextView>(R.id.decline_comment_reason)
        val input = sheetView
            .findViewById<android.widget.EditText>(R.id.decline_comment_input)
        val cancel = sheetView
            .findViewById<com.google.android.material.button.MaterialButton>(
                R.id.decline_comment_cancel,
            )
        val submit = sheetView
            .findViewById<com.google.android.material.button.MaterialButton>(
                R.id.decline_comment_submit,
            )

        reasonText.text = reason.text

        input.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                submit.isEnabled = s?.toString()?.isNotBlank() == true
            }
        })

        cancel.setOnClickListener { sheet.dismiss() }
        submit.setOnClickListener {
            val comment = input.text?.toString()?.trim().orEmpty()
            sheet.dismiss()
            declineSubmissionRelay.accept(
                DeclineSubmission(
                    reasonCode = reason.code,
                    reasonComment = comment.takeIf { it.isNotEmpty() },
                )
            )
        }

        // Expand on show so the keyboard slides in over a fully open
        // sheet instead of fighting the half-state drag, and request
        // focus + soft input so the moderator can start typing right
        // away without an extra tap on the field.
        sheet.behavior.skipCollapsed = true
        sheet.behavior.state = com.google.android.material.bottomsheet
            .BottomSheetBehavior.STATE_EXPANDED
        sheet.setOnShowListener {
            input.requestFocus()
            sheet.window?.setSoftInputMode(
                android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE,
            )
        }

        sheet.setContentView(sheetView)
        sheet.show()
    }

    override fun showSnackbar(text: String) {
        Snackbar.make(recycler, text, Snackbar.LENGTH_SHORT).show()
    }

    override fun showMenu(
        isFavorite: Boolean,
        canEdit: Boolean,
        canUploadVersion: Boolean,
        canUnlink: Boolean,
        canUnpublish: Boolean,
        canDelete: Boolean,
        installExistingTitle: String?
    ) {
        overflowState = DetailsOverflowState(
            canEdit = canEdit,
            canUploadVersion = canUploadVersion,
            canUnlink = canUnlink,
            canUnpublish = canUnpublish,
            canDelete = canDelete,
            installExistingTitle = installExistingTitle,
        )
        toolbar.menu.clear()
        toolbar.inflateMenu(R.menu.details_menu)
        if (isFavorite) {
            toolbar.menu.removeItem(R.id.mark_favorite)
        } else {
            toolbar.menu.removeItem(R.id.unmark_favorite)
        }
        toolbar.invalidateMenu()
    }

    override fun hideMenu() {
        overflowState = null
        toolbar.dismissOverflowPopupMenu()
        toolbar.menu.clear()
        toolbar.invalidateMenu()
    }

    private fun showOverflowMenu() {
        val state = overflowState ?: return
        toolbar.showOverflowPopupMenu(
            menuRes = R.menu.details_overflow_menu,
            prepare = { menu ->
                if (state.installExistingTitle != null) {
                    menu.findItem(R.id.install_existing)?.title = state.installExistingTitle
                } else {
                    menu.removeItem(R.id.install_existing)
                }
                if (!state.canUploadVersion) {
                    menu.removeItem(R.id.upload_version)
                }
                if (!state.canEdit) {
                    menu.removeItem(R.id.edit_meta)
                }
                if (!state.canUnlink) {
                    menu.removeItem(R.id.unlink)
                }
                if (!state.canUnpublish) {
                    menu.removeItem(R.id.unpublish)
                }
                if (!state.canDelete) {
                    menu.removeItem(R.id.delete)
                } else {
                    menu.removeItem(R.id.abuse)
                }
            },
            onItemClick = ::handleMenuItem,
        )
    }

    private fun handleMenuItem(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.share -> shareRelay.accept(Unit)
            R.id.upload_version -> uploadVersionRelay.accept(Unit)
            R.id.edit_meta -> editRelay.accept(Unit)
            R.id.unpublish -> unpublishRelay.accept(Unit)
            R.id.unlink -> unlinkRelay.accept(Unit)
            R.id.delete -> deleteRelay.accept(false)
            R.id.abuse -> abuseRelay.accept(Unit)
            R.id.mark_favorite -> favoriteRelay.accept(true)
            R.id.unmark_favorite -> favoriteRelay.accept(false)
            R.id.install_existing -> installExistingRelay.accept(Unit)
            else -> return false
        }
        return true
    }

    override fun showModeration() {
        moderation.show()
        // The bar has taken over the bottom edge along with the
        // navigation inset — the list ends right above it.
        recycler.updatePadding(bottom = 0)
    }

    override fun showAIReview(decision: Int, title: String, reasonText: String?) {
        val (accentRes, textRes) = when (decision) {
            1 -> R.color.block_success_color to R.color.block_success_text_color
            -1 -> R.color.block_error_color to R.color.block_error_text_color
            else -> R.color.block_warning_color to R.color.block_warning_text_color
        }
        aiReviewIcon.setColorFilter(ContextCompat.getColor(context, accentRes))
        aiReviewTitle.text = title
        aiReviewTitle.setTextColor(ContextCompat.getColor(context, textRes))
        if (reasonText.isNullOrBlank()) {
            aiReviewReason.visibility = View.GONE
            aiReviewChevron.visibility = View.GONE
            aiReviewCard.isClickable = false
        } else {
            aiReviewReasonText = reasonText
            aiReviewReason.visibility = View.VISIBLE
            setAIReviewExpanded(expanded = false)
            // The note only unfolds when the summary actually cuts
            // something off — a chevron over two lines of text would
            // promise more than there is.
            aiReviewCard.isClickable = false
            aiReviewReason.doOnPreDraw {
                val expandable = aiReviewReason.isEllipsized()
                aiReviewChevron.isVisible = expandable
                aiReviewCard.isClickable = expandable
            }
        }
        aiReviewCard.visibility = View.VISIBLE
    }

    override fun hideAIReview() {
        aiReviewCard.visibility = View.GONE
    }

    private fun setAIReviewExpanded(expanded: Boolean) {
        aiReviewExpanded = expanded
        with(aiReviewReason) {
            if (expanded) {
                // No ellipsis unfolded — an ellipsized layout ends at
                // the last line and there would be nothing to scroll to.
                ellipsize = null
                maxLines = expandedReasonLines()
                movementMethod = ScrollingMovementMethod()
            } else {
                movementMethod = null
                // The movement method leaves the text in a spannable
                // buffer, and the trailing ellipsis never shows up on
                // that path — put the plain text back before folding.
                setText(aiReviewReasonText, TextView.BufferType.NORMAL)
                ellipsize = TextUtils.TruncateAt.END
                maxLines = COLLAPSED_REASON_LINES
                scrollTo(0, 0)
            }
        }
        // The chevron points at what the tap does, not at the state:
        // up to unfold the note, down to fold it back.
        aiReviewChevron.animate()
            .rotation(if (expanded) 0f else 180f)
            .setDuration(DURATION_SHORT)
            .start()
    }

    /**
     * Unfolded, the note takes at most a share of the list area and
     * scrolls inside itself past that: the moderator is judging the app
     * page, and the page has to stay readable behind the bar.
     */
    private fun expandedReasonLines(): Int {
        val available = recycler.height.takeIf { it > 0 }
            ?: context.resources.displayMetrics.heightPixels
        val lineHeight = aiReviewReason.lineHeight.takeIf { it > 0 }
            ?: return COLLAPSED_REASON_LINES
        val lines = (available * EXPANDED_REASON_RATIO / lineHeight).toInt()
        return lines.coerceAtLeast(COLLAPSED_REASON_LINES + 1)
    }

    private fun TextView.isEllipsized(): Boolean {
        val layout = layout ?: return false
        val lastLine = layout.lineCount - 1
        return lastLine >= 0 && layout.getEllipsisCount(lastLine) > 0
    }

    override fun showError() {
        error.show()
    }

    override fun hideError() {
        error.hide()
    }

    override fun showNotFound() {
        notFound.show()
    }

    override fun hideNotFound() {
        notFound.hide()
    }

    override fun showUnauthorizedError() {
        Snackbar
            .make(recycler, R.string.authorization_required_message, Snackbar.LENGTH_INDEFINITE)
            .setAction(R.string.login_button) {
                loginRelay.accept(Unit)
            }
            .show()
    }

    override fun showCapabilityDenied(capability: Capability) {
        val text = CapabilityHintResolver(recycler.resources).resolveText(capability)
        Snackbar.make(recycler, text, Snackbar.LENGTH_LONG).show()
    }

    override fun showDeletionDialog() {
        dialog?.dismiss()
        dialog = MaterialAlertDialogBuilder(context)
            .setTitle(context.resources.getString(R.string.delete_app_title))
            .setMessage(context.resources.getString(R.string.delete_app_message))
            .setNegativeButton(R.string.yes) { _, _ ->
                deleteRelay.accept(true)
            }
            .setPositiveButton(R.string.no, null)
            .create()
        dialog?.show()
    }

    override fun showUnpublishDialog() {
        dialog?.dismiss()
        dialog = MaterialAlertDialogBuilder(context)
            .setTitle(context.resources.getString(R.string.unpublish_app_title))
            .setMessage(context.resources.getString(R.string.unpublish_app_message))
            .setPositiveButton(R.string.unpublish_file) { _, _ ->
                unpublishConfirmRelay.accept(Unit)
            }
            .setNegativeButton(R.string.cancel, null)
            .create()
        dialog?.show()
    }

    override fun showSecurityWarningDialog(title: String, message: String, downloadButton: String) {
        dialog?.dismiss()
        dialog = MaterialAlertDialogBuilder(context)
            .setTitle(title)
            .setMessage(message)
            .setNegativeButton(downloadButton) { _, _ ->
                securityDownloadConfirmRelay.accept(Unit)
            }
            .setPositiveButton(R.string.cancel, null)
            .create()
        dialog?.show()
    }

    override fun showAbiWarningDialog(title: String, message: String, downloadButton: String) {
        dialog?.dismiss()
        dialog = MaterialAlertDialogBuilder(context)
            .setTitle(title)
            .setMessage(message)
            .setNegativeButton(downloadButton) { _, _ ->
                abiDownloadConfirmRelay.accept(Unit)
            }
            .setPositiveButton(R.string.cancel, null)
            .create()
        dialog?.show()
    }

    override fun showReplaceDialog(
        title: String,
        message: String,
        removeButton: String,
        installOverButton: String?
    ) {
        dialog?.dismiss()
        val builder = MaterialAlertDialogBuilder(context)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton(removeButton) { _, _ ->
                replaceConfirmRelay.accept(true)
            }
            .setNegativeButton(R.string.cancel, null)
        installOverButton?.let {
            builder.setNeutralButton(it) { _, _ ->
                replaceConfirmRelay.accept(false)
            }
        }
        dialog = builder.create()
        dialog?.show()
    }

    override fun navigationClicks(): Observable<Unit> = navigationRelay

    override fun swipeRefresh(): Observable<Unit> = refreshRelay

    override fun shareClicks(): Observable<Unit> = shareRelay

    override fun editClicks(): Observable<Unit> = editRelay

    override fun uploadVersionClicks(): Observable<Unit> = uploadVersionRelay

    override fun unpublishClicks(): Observable<Unit> = unpublishRelay

    override fun unpublishConfirmClicks(): Observable<Unit> = unpublishConfirmRelay

    override fun unlinkClicks(): Observable<Unit> = unlinkRelay

    override fun deleteClicks(): Observable<Boolean> = deleteRelay

    override fun abuseClicks(): Observable<Unit> = abuseRelay

    override fun retryClicks(): Observable<Unit> = retryRelay

    override fun versionClicks(): Observable<VersionItem> = versionRelay

    override fun moderationClicks(): Observable<Boolean> = moderationRelay

    override fun reasonPicked(): Observable<RejectionReason> = reasonPickedRelay

    override fun declineConfirmed(): Observable<DeclineSubmission> = declineSubmissionRelay

    override fun favoriteClicks(): Observable<Boolean> = favoriteRelay

    override fun loginClicks(): Observable<Unit> = loginRelay

    override fun installExistingClicks(): Observable<Unit> = installExistingRelay

    override fun replaceConfirmClicks(): Observable<Boolean> = replaceConfirmRelay

    override fun securityDownloadConfirmClicks(): Observable<Unit> = securityDownloadConfirmRelay

    override fun abiDownloadConfirmClicks(): Observable<Unit> = abiDownloadConfirmRelay

    override fun onDismiss() {
        toolbar.dismissOverflowPopupMenu()
        dialog?.dismiss()
    }

}

private data class DetailsOverflowState(
    val canEdit: Boolean,
    val canUploadVersion: Boolean,
    val canUnlink: Boolean,
    val canUnpublish: Boolean,
    val canDelete: Boolean,
    val installExistingTitle: String?,
)

private const val DURATION_MEDIUM = 300L
private const val DURATION_SHORT = 150L
private const val COLLAPSED_REASON_LINES = 3
private const val EXPANDED_REASON_RATIO = 0.35f

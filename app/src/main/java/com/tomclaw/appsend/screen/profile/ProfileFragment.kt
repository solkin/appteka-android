package com.tomclaw.appsend.screen.profile

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.tomclaw.appsend.util.adapter.ItemBinder
import com.tomclaw.appsend.util.adapter.AdapterPresenter
import com.tomclaw.appsend.util.adapter.SimpleRecyclerAdapter
import com.tomclaw.appsend.appComponent
import com.tomclaw.appsend.R
import com.tomclaw.appsend.screen.auth.request_code.createRequestCodeActivityIntent
import com.tomclaw.appsend.screen.change_email.createChangeEmailActivityIntent
import com.tomclaw.appsend.screen.details.createDetailsActivityIntent
import com.tomclaw.appsend.screen.downloads.createDownloadsActivityIntent
import com.tomclaw.appsend.screen.edit_profile.createEditProfileActivityIntent
import com.tomclaw.appsend.screen.favorite.createFavoriteActivityIntent
import com.tomclaw.appsend.screen.feed.createFeedActivityIntent
import com.tomclaw.appsend.screen.gallery.GalleryItem
import com.tomclaw.appsend.screen.gallery.createGalleryActivityIntent
import com.tomclaw.appsend.screen.home.HomeFragment
import com.tomclaw.appsend.screen.moderation.createModerationActivityIntent
import com.tomclaw.appsend.screen.profile.di.PROFILE_ADAPTER_PRESENTER
import com.tomclaw.appsend.screen.profile.di.ProfileModule
import com.tomclaw.appsend.screen.reviews.createReviewsActivityIntent
import com.tomclaw.appsend.screen.subscriptions.Tab
import com.tomclaw.appsend.screen.subscriptions.createSubscriptionsActivityIntent
import com.tomclaw.appsend.screen.uploads.createUploadsActivityIntent
import com.tomclaw.appsend.util.Analytics
import com.tomclaw.appsend.util.ZipParcelable
import com.tomclaw.appsend.util.getParcelableCompat
import javax.inject.Inject
import javax.inject.Named

class ProfileFragment : Fragment(), ProfilePresenter.ProfileRouter, HomeFragment {

    @Inject
    lateinit var presenter: ProfilePresenter

    @Inject
    @Named(PROFILE_ADAPTER_PRESENTER)
    lateinit var adapterPresenter: AdapterPresenter

    @Inject
    lateinit var binder: ItemBinder

    @Inject
    lateinit var analytics: Analytics

    private val authLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == AppCompatActivity.RESULT_OK) {
                presenter.onAuthorized()
            }
        }

    private val refreshProfileLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == AppCompatActivity.RESULT_OK) {
                presenter.onProfileEdited()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        val userId = arguments?.getInt(ARG_USER_ID)
        val withToolbar = arguments?.getBoolean(ARG_WITH_TOOLBAR, false)

        val presenterState = savedInstanceState
            ?.getParcelableCompat(KEY_PRESENTER_STATE, ZipParcelable::class.java)
            ?.restore<Bundle>()
        requireContext().appComponent
            .profileComponent(ProfileModule(userId, withToolbar, presenterState))
            .inject(fragment = this)

        super.onCreate(savedInstanceState)

        if (savedInstanceState == null) {
            analytics.trackEvent("open-profile-fragment")
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.profile_fragment, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val adapter = SimpleRecyclerAdapter(adapterPresenter, binder)
        val profileView = ProfileViewImpl(view, adapter)

        presenter.attachView(profileView)
    }

    override fun onStart() {
        super.onStart()
        presenter.attachRouter(this)
    }

    override fun onResume() {
        super.onResume()
        presenter.onResume()
    }

    override fun onStop() {
        presenter.detachRouter()
        super.onStop()
    }

    override fun onDestroy() {
        presenter.detachView()
        super.onDestroy()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putParcelable(KEY_PRESENTER_STATE, ZipParcelable(presenter.saveState()))
    }

    override fun openUserFilesScreen(userId: Int) {
        val context = context ?: return
        val intent = createUploadsActivityIntent(context, userId)
        refreshProfileLauncher.launch(intent)
    }

    override fun openDetailsScreen(appId: String, label: String?) {
        val context = context ?: return
        val intent = createDetailsActivityIntent(
            context,
            appId,
            label = label.orEmpty(),
            moderation = false,
            finishOnly = true
        )
        refreshProfileLauncher.launch(intent)
    }

    override fun openRefScreen(ref: String, label: String?) {
        val context = context ?: return
        val intent = createDetailsActivityIntent(
            context = context,
            ref = ref,
            label = label.orEmpty(),
            moderation = false,
            finishOnly = true
        )
        refreshProfileLauncher.launch(intent)
    }

    override fun openFavoriteScreen(userId: Int) {
        val context = context ?: return
        val intent = createFavoriteActivityIntent(context, userId)
        startActivity(intent)
    }

    override fun openDownloadsScreen(userId: Int) {
        val context = context ?: return
        val intent = createDownloadsActivityIntent(context, userId)
        startActivity(intent)
    }

    override fun openReviewsScreen(userId: Int) {
        val context = context ?: return
        val intent = createReviewsActivityIntent(context, userId)
        startActivity(intent)
    }

    override fun openShareUrlDialog(text: String) {
        val intent = Intent().apply {
            setAction(Intent.ACTION_SEND)
            putExtra(Intent.EXTRA_TEXT, text)
            setType("text/plain")
        }
        val chooser = Intent.createChooser(intent, resources.getText(R.string.send_url_to))
        startActivity(chooser)
    }

    override fun openLoginScreen() {
        val context = context ?: return
        val intent = createRequestCodeActivityIntent(context)
        authLauncher.launch(intent)
    }

    override fun openFeedScreen(userId: Int) {
        val context = context ?: return
        val intent = createFeedActivityIntent(context, userId)
        startActivity(intent)
    }

    override fun openSubscribersScreen(userId: Int, userName: String?) {
        val context = context ?: return
        val intent = createSubscriptionsActivityIntent(
            context, userId, activeTab = Tab.SUBSCRIBERS, userName = userName
        )
        startActivity(intent)
    }

    override fun openPublishersScreen(userId: Int, userName: String?) {
        val context = context ?: return
        val intent = createSubscriptionsActivityIntent(
            context, userId, activeTab = Tab.PUBLISHERS, userName = userName
        )
        startActivity(intent)
    }

    override fun openModerationScreen() {
        val context = context ?: return
        val intent = createModerationActivityIntent(context)
        startActivity(intent)
    }

    override fun openChangeEmailScreen() {
        val context = context ?: return
        val intent = createChangeEmailActivityIntent(context)
        startActivity(intent)
    }

    override fun openEditProfileScreen() {
        val context = context ?: return
        val intent = createEditProfileActivityIntent(context)
        refreshProfileLauncher.launch(intent)
    }

    override fun openGallery(url: String) {
        val context = context ?: return
        val item = GalleryItem(uri = android.net.Uri.parse(url), width = 0, height = 0)
        val intent = createGalleryActivityIntent(context, listOf(item), startIndex = 0)
        startActivity(intent)
    }

    override fun leaveScreen() {
        activity?.onBackPressedDispatcher?.onBackPressed()
    }

    override fun handleEvent(data: Intent?) {}

}

fun createProfileFragment(): ProfileFragment = ProfileFragment()

fun createProfileFragment(
    userId: Int,
    withToolbar: Boolean = true,
): ProfileFragment = ProfileFragment().apply {
    arguments = Bundle().apply {
        putInt(ARG_USER_ID, userId)
        putBoolean(ARG_WITH_TOOLBAR, withToolbar)
    }
}

private const val KEY_PRESENTER_STATE = "presenter_state"
private const val ARG_USER_ID = "user_id"
private const val ARG_WITH_TOOLBAR = "with_toolbar"

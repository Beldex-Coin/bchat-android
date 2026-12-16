package io.beldex.bchat.home

import android.app.Activity
import android.app.AlertDialog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.IntentSender
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.content.res.Configuration.ORIENTATION_LANDSCAPE
import android.content.res.Resources
import android.graphics.Canvas
import android.graphics.Rect
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import android.view.MenuItem
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.view.menu.MenuAdapter
import androidx.appcompat.view.menu.MenuBuilder
import androidx.appcompat.widget.ListPopupWindow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.os.bundleOf
import androidx.core.view.GravityCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.drawerlayout.widget.DrawerLayout
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.beldex.libbchat.messaging.MessagingModuleConfiguration
import com.beldex.libbchat.messaging.jobs.JobQueue
import com.beldex.libbchat.messaging.sending_receiving.MessageSender
import com.beldex.libbchat.mnode.MnodeAPI
import com.beldex.libbchat.mnode.OnionRequestAPI
import com.beldex.libbchat.utilities.Address
import com.beldex.libbchat.utilities.GroupRecord
import com.beldex.libbchat.utilities.GroupUtil
import com.beldex.libbchat.utilities.ProfilePictureModifiedEvent
import com.beldex.libbchat.utilities.TextSecurePreferences
import com.beldex.libbchat.utilities.TextSecurePreferences.Companion.getLanguage
import com.beldex.libbchat.utilities.dynamiclanguage.LocaleParser.Companion.findBestMatchingLocaleForLanguage
import com.beldex.libbchat.utilities.recipients.Recipient
import com.beldex.libsignal.utilities.Log
import com.beldex.libsignal.utilities.ThreadUtils
import com.beldex.libsignal.utilities.hexEncodedPublicKey
import com.beldex.libsignal.utilities.toHexString
import com.bumptech.glide.Glide
import com.bumptech.glide.RequestManager
import com.google.android.gms.tasks.Task
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.UpdateAvailability
import dagger.hilt.android.AndroidEntryPoint
import io.beldex.bchat.ApplicationContext
import io.beldex.bchat.BuildConfig
import io.beldex.bchat.CheckOnline
import io.beldex.bchat.PassphraseRequiredActionBarActivity
import io.beldex.bchat.R
import io.beldex.bchat.archivechats.ArchiveChatViewModel
import io.beldex.bchat.components.ProfilePictureView
import io.beldex.bchat.compose_utils.BChatTheme
import io.beldex.bchat.compose_utils.ComposeDialogContainer
import io.beldex.bchat.compose_utils.DialogType
import io.beldex.bchat.conversation.v2.ConversationActivityV2
import io.beldex.bchat.conversation.v2.ConversationViewModel
import io.beldex.bchat.conversation_v2.NewChatConversationActivity
import io.beldex.bchat.conversation_v2.NewGroupConversationActivity
import io.beldex.bchat.conversation_v2.NewGroupConversationType
import io.beldex.bchat.crypto.IdentityKeyUtil
import io.beldex.bchat.database.BeldexMessageDatabase
import io.beldex.bchat.database.BeldexThreadDatabase
import io.beldex.bchat.database.GroupDatabase
import io.beldex.bchat.database.MmsDatabase
import io.beldex.bchat.database.MmsSmsDatabase
import io.beldex.bchat.database.ReactionDatabase
import io.beldex.bchat.database.RecipientDatabase
import io.beldex.bchat.database.SmsDatabase
import io.beldex.bchat.database.ThreadDatabase
import io.beldex.bchat.database.model.ThreadRecord
import io.beldex.bchat.databinding.ActivityHomeBinding
import io.beldex.bchat.dependencies.DatabaseComponent
import io.beldex.bchat.drawer.ClickListener
import io.beldex.bchat.drawer.NavigationItemModel
import io.beldex.bchat.drawer.NavigationRVAdapter
import io.beldex.bchat.drawer.RecyclerTouchListener
import io.beldex.bchat.groups.CreateClosedGroupActivity
import io.beldex.bchat.groups.OpenGroupManager
import io.beldex.bchat.home.search.GlobalSearchAdapter
import io.beldex.bchat.home.search.GlobalSearchInputLayout
import io.beldex.bchat.home.search.GlobalSearchViewModel
import io.beldex.bchat.home.search.RecyclerViewDivider
import io.beldex.bchat.my_account.ui.MyAccountActivity
import io.beldex.bchat.my_account.ui.MyAccountScreens
import io.beldex.bchat.notifications.PushRegistry
import io.beldex.bchat.onboarding.SeedActivity
import io.beldex.bchat.onboarding.SeedReminderViewDelegate
import io.beldex.bchat.preferences.NotificationSettingsActivity
import io.beldex.bchat.preferences.PrivacySettingsActivity
import io.beldex.bchat.repository.ConversationRepository
import io.beldex.bchat.search.SearchActivityResults
import io.beldex.bchat.service.WebRtcCallService
import io.beldex.bchat.util.ActivityDispatcher
import io.beldex.bchat.util.ConfigurationMessageUtilities
import io.beldex.bchat.util.FirebaseRemoteConfigUtil
import io.beldex.bchat.util.Helper
import io.beldex.bchat.util.IP2Country
import io.beldex.bchat.util.SaveYourSeedDialogBox
import io.beldex.bchat.util.UiMode
import io.beldex.bchat.util.UiModeUtilities
import io.beldex.bchat.util.disableClipping
import io.beldex.bchat.util.parcelable
import io.beldex.bchat.util.push
import io.beldex.bchat.util.show
import io.beldex.bchat.util.toPx
import io.beldex.bchat.webrtc.CallViewModel
import io.beldex.bchat.webrtc.NetworkChangeReceiver
import io.beldex.bchat.webrtc.WebRTCComposeActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import nl.komponents.kovenant.ui.failUi
import nl.komponents.kovenant.ui.successUi
import org.apache.commons.lang3.time.DurationFormatUtils
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode
import timber.log.Timber
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import kotlin.jvm.java
import kotlin.math.abs
import kotlin.math.roundToInt


@AndroidEntryPoint
class HomeActivity : PassphraseRequiredActionBarActivity(), SeedReminderViewDelegate,
    UserDetailsBottomSheet.UserDetailsBottomSheetListener, ConversationClickListener,
    NewConversationButtonSetViewDelegate,
    GlobalSearchInputLayout.GlobalSearchInputLayoutListener, ConversationActionDialog.ConversationActionDialogListener {

    private lateinit var binding: ActivityHomeBinding

    private val globalSearchViewModel by viewModels<GlobalSearchViewModel>()
    private val archiveChatViewModel by viewModels<ArchiveChatViewModel>()
    private val callViewModel by viewModels<CallViewModel>()
    private val homeViewModel: HomeFragmentViewModel by viewModels()
    private val globalSearchAdapter = GlobalSearchAdapter {model ->  }

    private var chatOptionsPopup: ListPopupWindow? = null
    private var chatOptionsAnchor: View? = null
    private var chatOptionsMenuAdapter: MenuAdapter? = null
    private var chatOptionsThread: ThreadRecord? = null
    private var chatOptionsPosition: Int = -1


    @Inject
    lateinit var textSecurePreferences: TextSecurePreferences
    @Inject
    lateinit var viewModelFactory: ConversationViewModel.AssistedFactory
    @Inject lateinit var pushRegistry: PushRegistry
    @Inject
    lateinit var mmsSmsDatabase: MmsSmsDatabase
    @Inject
    lateinit var recipientDatabase: RecipientDatabase
    @Inject
    lateinit var groupDb: GroupDatabase
    @Inject
    lateinit var beldexThreadDb: BeldexThreadDatabase
    @Inject
    lateinit var repository : ConversationRepository

    private lateinit var glide: RequestManager
    private var broadcastReceiver: BroadcastReceiver? = null
    private var uiJob: Job? = null
    private val callDurationFormat = "HH:mm:ss"

    private val publicKey: String
        get() {
            return getUserLocalPublicKey()
        }

    private fun getUserLocalPublicKey(): String {
        TextSecurePreferences.getLocalNumber(this)?.takeIf { it.isNotBlank() }?.let {
            return it
        }

        val userPublicKey = IdentityKeyUtil.getIdentityKeyPair(this).hexEncodedPublicKey
        TextSecurePreferences.setLocalNumber(this, userPublicKey)
        return userPublicKey
    }

    /*Hales63*/
    private val homeAdapter: HomeAdapter by lazy {
        HomeAdapter(context = this, listener = this, threadDB = threadDb)
    }

    private lateinit var adapter: NavigationRVAdapter
    private val hexEncodedPublicKey: String
        get() {
            return TextSecurePreferences.getLocalNumber(this)!!
        }

    private val searchResultLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (it.resultCode == Activity.RESULT_OK) {
            it.data?.extras?.parcelable<SearchActivityResults>(SearchActivity.EXTRA_SEARCH_DATA)?.let { result ->
                when (result) {
                    is SearchActivityResults.Contact -> {
                        passGlobalSearchAdapterModelContactValue(result.address)
                    }
                    is SearchActivityResults.GroupConversation -> {
                        val groupAddress = Address.fromSerialized(result.groupEncodedId)
                        val threadId = threadDb.getThreadIdIfExistsFor(Recipient.from(this, groupAddress, false))
                        if (threadId >= 0) {
                            passGlobalSearchAdapterModelGroupConversationValue(threadId)
                        }
                    }
                    is SearchActivityResults.Message -> {
                        passGlobalSearchAdapterModelMessageValue(result.threadId,result.timeStamp,result.author)
                    }
                    is SearchActivityResults.SavedMessage -> {
                        passGlobalSearchAdapterModelSavedMessagesValue(result.address)
                    }
                    else -> {}
                }
            }
        }
    }


    //New Line App Update
    private var appUpdateManager: AppUpdateManager? = null
    private val immediateAppUpdateRequestCode = 125

    companion object {
        const val SHORTCUT_LAUNCHER = "short_cut_launcher"

        var REQUEST_URI = "uri"
        const val reportIssueBChatID = BuildConfig.REPORT_ISSUE_ID
    }
    @Inject
    lateinit var remoteConfig: FirebaseRemoteConfigUtil
    private var networkChangedReceiver: NetworkChangeReceiver? = null
    private val broadcastReceivers = mutableListOf<BroadcastReceiver>()

    @Inject
    lateinit var reactionDb: ReactionDatabase
    @Inject
    lateinit var beldexMessageDb: BeldexMessageDatabase
    @Inject
    lateinit var smsDb: SmsDatabase
    @Inject
    lateinit var mmsDb: MmsDatabase
    @Inject
    lateinit var threadDb: ThreadDatabase
    private val reactWithAnyEmojiStartPage = -1
    private lateinit var items: ArrayList<NavigationItemModel>

    // region Lifecycle
    override fun onCreate(savedInstanceState: Bundle?, isReady: Boolean) {
        super.onCreate(savedInstanceState, isReady)
        // Set content view
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setupToolbarInsets()
        setSupportActionBar(binding.toolbar)

        items = arrayListOf(
            NavigationItemModel(R.drawable.ic_settings_outline, getString(R.string.activity_settings_title)),
            NavigationItemModel(R.drawable.ic_notification_outline, getString(R.string.notification)),
            NavigationItemModel(R.drawable.ic_msg_rqst_outline, getString(R.string.activity_message_requests_title)),
            NavigationItemModel(R.drawable.ic_recovery_seed_outline, getString(R.string.activity_settings_recovery_phrase_button_title)),
            NavigationItemModel(R.drawable.ic_language, getString(R.string.language)),
            NavigationItemModel(R.drawable.ic_report_issue_outline,getString(R.string.report_issue)),
            NavigationItemModel(R.drawable.ic_help_outline, getString(R.string.help)),
            NavigationItemModel(R.drawable.ic_invite_outline, getString(R.string.invite)),
            NavigationItemModel(R.drawable.ic_about_outline, getString(R.string.about))
        )

        glide = Glide.with(this)
        binding.profileButton.root.glide = glide

        binding.navigationMenu.navigationRv.layoutManager = LinearLayoutManager(this)
        binding.navigationMenu.navigationRv.setHasFixedSize(true)
        updateAdapter(0)
        // Add Item Touch Listener
        binding.navigationMenu.navigationRv.addOnItemTouchListener(RecyclerTouchListener(this, object :
            ClickListener {
            override fun onClick(view: View, position: Int) {
                when (position) {
                    0 -> {
                        // # Privacy Activity
                        showPrivacySettings()
                    }
                    1 -> {
                        // # Notification Activity
                        showNotificationSettings()
                    }
                    2 -> {
                        // # Message Requests Activity
                        showMessageRequests()
                    }
                    3 -> {
                        // # Recovery Seed Activity
                        showSeed()
                    }
                    4 -> {
                        // # Choose Language Activity
                        showChooseLanguage()
                    }
                    5 -> {
                        // # Support
                        sendMessageToSupport()
                        binding.drawerLayout.closeDrawer(GravityCompat.END)
                    }
                    6 -> {
                        // # Help Activity
                        help()
                    }
                    7 -> {
                        // # Invite Activity
                        sendInvitation(hexEncodedPublicKey)
                    }
                    8 -> {
                        // # About Activity
                        showAbout()
                    }
                }
                // Don't highlight the 'Profile' and 'Like us on Facebook' item row
                if (position != 4 && position != 3) {
                    updateAdapter(position)
                }
                binding.drawerLayout.closeDrawer(GravityCompat.END, false)
            }
        }))

        binding.profileButton.root.setOnClickListener {
            binding.drawerLayout.openDrawer(GravityCompat.END)
        }
        binding.navigationMenu.drawerCloseIcon.setOnClickListener { binding.drawerLayout.closeDrawer(GravityCompat.END) }
        val activeUiMode = UiModeUtilities.getUserSelectedUiMode(this)
        binding.navigationMenu.drawerAppearanceToggleButton.isChecked = activeUiMode == UiMode.NIGHT

        binding.navigationMenu.drawerAppearanceToggleButton.setOnClickListener{
            if(binding.navigationMenu.drawerAppearanceToggleButton.isChecked){
                val uiMode = UiMode.entries[1]
                UiModeUtilities.setUserSelectedUiMode(this, uiMode)
            }
            else{
                val uiMode = UiMode.entries[0]
                UiModeUtilities.setUserSelectedUiMode(this, uiMode)
            }
        }
        binding.navigationMenu.drawerAppearanceToggleButton.setOnTouchListener { _, event ->
            event.actionMasked == MotionEvent.ACTION_MOVE
        }
        binding.navigationMenu.profileContainer.setOnClickListener{
            openSettings()
        }
        binding.navigationMenu.drawerProfileIcon.root.setOnClickListener {
            openSettings()
        }
        binding.navigationMenu.drawerProfileIcon.root.glide = glide
        binding.navigationMenu.drawerProfileIcon.root.isClickable = true
        binding.navigationMenu.drawerProfileId.text = String.format(this.resources.getString(R.string.id_format), hexEncodedPublicKey)
        binding.bchatToolbar.disableClipping()
        setupHeaderImage()

        homeAdapter.glide = glide
        binding.recyclerView.adapter = homeAdapter
        swipeHelper.attachToRecyclerView(binding.recyclerView)
        val itemDecorator = RecyclerViewDivider(this,
            R.drawable.ic_divider
            ,0,
            0
        )
        binding.recyclerView.addItemDecoration(itemDecorator)

        binding.createNewPrivateChatButton.setOnClickListener { openNewConversationChat() }

        homeViewModel.getObservable(this).observe(this) { newData ->
            val manager = binding.recyclerView.layoutManager as LinearLayoutManager
            val firstPos = manager.findFirstVisibleItemPosition()
            val offsetTop = if (firstPos >= 0) {
                manager.findViewByPosition(firstPos)?.let { view ->
                    view.top - manager.paddingTop
                } ?: 0
            } else 0
            val messageRequestCount = threadDb.unapprovedConversationCount
            var request = emptyList<ThreadRecord>()
            if (messageRequestCount > 0 && !TextSecurePreferences.hasHiddenMessageRequests(this)) {
                threadDb.unapprovedConversationList.use { openCursor ->
                    val reader = threadDb.readerFor(openCursor)
                    val threads = mutableListOf<ThreadRecord>()
                    while (true) {
                        threads += reader.next ?: break
                    }
                    threads.sortedByDescending { it.dateReceived }
                    request = threads
                }
            }
            binding.requests.setContent {
                BChatTheme {
                    MessageRequestsView(
                        requests = request,
                        openSearch = {
                            Intent(this, SearchActivity::class.java).also {
                                searchResultLauncher.launch(it)
                            }
                        },
                        ignoreRequest = {
                            val dialog = ConversationActionDialog()
                            dialog.apply {
                                arguments = Bundle().apply {
                                    putSerializable(ConversationActionDialog.EXTRA_THREAD_RECORD, it)
                                    putSerializable(ConversationActionDialog.EXTRA_DIALOG_TYPE, HomeDialogType.IgnoreRequest)
                                }
                                setListener(this@HomeActivity)
                            }
                            dialog.show(supportFragmentManager, ConversationActionDialog.TAG)
                        },
                        openChat = {
                            onConversationClick(it.threadId)
                        },
                        modifier =Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal=16.dp
                            )
                    )
                }
            }
            homeAdapter.data = newData
            if(firstPos >= 0) { manager.scrollToPositionWithOffset(firstPos, offsetTop) }
            //setupMessageRequestsBanner()
            updateEmptyState()
            ArchiveChatCountRepository.refreshArchiveCount(threadDb)
        }
        ApplicationContext.getInstance(this).typingStatusRepository.typingThreads.observe(this) { threadIds ->
            homeAdapter.typingThreadIDs = (threadIds ?: setOf())
        }
        homeViewModel.tryUpdateChannel()

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                ArchiveChatCountRepository.archiveCount.collect { count ->
                    updateArchiveCountUI(count)
                }
            }
        }

        // Observe blocked contacts changed events
        val broadcastReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                binding.recyclerView.adapter!!.notifyDataSetChanged()
            }
        }
        this.broadcastReceiver = broadcastReceiver
        LocalBroadcastManager.getInstance(this).registerReceiver(broadcastReceiver, IntentFilter("blockedContactsChanged"))
        //PathStatus
        registerObservers()
        callLifeCycleScope(binding.recyclerView, mmsSmsDatabase,globalSearchAdapter,publicKey,binding.profileButton.root,binding.navigationMenu.drawerProfileName,binding.navigationMenu.drawerProfileIcon.root)
        binding.chatButtons.setContent {
            BChatTheme {
                NewChatButtons(
                    openNewConversationChat = {
                        openNewConversationChat()
                    },
                )
            }
        }

        updateDrawerWidth()
        binding.drawerLayout.addDrawerListener(object : DrawerLayout.SimpleDrawerListener() {
            override fun onDrawerSlide(drawerView: View, slideOffset: Float) {
                updateDrawerWidth()
                binding.navigationMenu.menuContainer.translationX = -this@HomeActivity.toPx(16) * slideOffset
            }

            override fun onDrawerOpened(drawerView: View) {
                binding.navigationMenu.menuContainer.translationX = -this@HomeActivity.toPx(16)
            }

            override fun onDrawerClosed(drawerView: View) {
                binding.navigationMenu.menuContainer.translationX = 0f
            }
        })
        binding.navigationMenu.version.text = resources.getString(R.string.version_name).format(BuildConfig.VERSION_NAME)

        val statusBarHeight = resources.getDimensionPixelSize(resources.getIdentifier("status_bar_height", "dimen", "android"))
        binding.navigationMenu.menuContainer.apply {
            val lp = layoutParams as? DrawerLayout.LayoutParams
            lp?.let {
                it.topMargin += statusBarHeight
                layoutParams = it
            }
        }

        networkChangedReceiver = NetworkChangeReceiver(::networkChange)
        networkChangedReceiver!!.register(this)

        IP2Country.configureIfNeeded(this@HomeActivity)
        EventBus.getDefault().register(this@HomeActivity)

        //New Line App Update
        /*binding.airdropIcon.setAnimation(R.raw.airdrop_animation_top)
        binding.airdropIcon.setOnClickListener { callAirdropUrl() }*/
        appUpdateManager = AppUpdateManagerFactory.create(applicationContext)
        checkUpdate()


        lifecycleScope.launch {
            delay(2000)
            val showPromotion = remoteConfig.showPromotionalOffer()
            val dialogClicked = textSecurePreferences.getPromotionDialogClicked()
            val ignoredCount = textSecurePreferences.getPromotionDialogIgnoreCount()
            if (showPromotion && !dialogClicked && ignoredCount < 3) {
                val dialog = PromotionOfferDialog.newInstance()
                dialog.isCancelable = false
                dialog.show(supportFragmentManager, PromotionOfferDialog.TAG)
            }
        }

        /*if(TextSecurePreferences.getAirdropAnimationStatus(this)) {
            //New Line AirDrop
            TextSecurePreferences.setAirdropAnimationStatus(this,false)
            launchSuccessLottieDialog()
        }*/
    }

    private fun networkChange(networkAvailable: Boolean) {
        if (networkAvailable) {
            checkIsBnsHolder()
        }
    }

    private fun updateArchiveCountUI(count: Int) {
        if (count != 0) {
            binding.archiveChatCardView.visibility=View.VISIBLE
            binding.archiveChatDivider.visibility=View.VISIBLE
            binding.archiveChatCardView.setContent {
                BChatTheme {
                    ArchiveChatView(
                        count = count,
                        onRequestClick={
                            showArchiveChats()
                        },
                        context=this
                    )
                }
            }
        } else {
            binding.archiveChatCardView.visibility=View.GONE
            binding.archiveChatDivider.visibility=View.GONE
        }
    }

    private fun checkIsBnsHolder(){
        val isBnsHolder = TextSecurePreferences.getIsBNSHolder(this)
        val publicKey = TextSecurePreferences.getLocalNumber(this)
        if(!isBnsHolder.isNullOrEmpty() && !publicKey.isNullOrEmpty()){
            verifyBNS(isBnsHolder,publicKey,this) {
                if (!it) {
                    TextSecurePreferences.setIsBNSHolder(this, null)
                    MessagingModuleConfiguration.shared.storage.setIsBnsHolder(publicKey, false)
                    updateProfileButton()
                }
            }
        }
    }

    private fun verifyBNS(bnsName: String, publicKey: String?, context: Context, result: (status: Boolean) -> Unit) {
        // This could be an BNS name
        MnodeAPI.getBchatID(bnsName).successUi { hexEncodedPublicKey ->
            if(hexEncodedPublicKey == publicKey){
                result(true)
            }else{
                result(false)
                Toast.makeText(context, context.resources.getString(R.string.invalid_bns_warning_message), Toast.LENGTH_SHORT).show()
            }
        }.failUi { exception ->
            var message =
                context.resources.getString(R.string.bns_name_changed_warning_message)
            exception.localizedMessage?.let {
                message = context.resources.getString(R.string.bns_name_changed_warning_message)
                Log.d("Beldex", "BNS exception $it")
            }
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            result(false)
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onUpdateProfileEvent(event: ProfilePictureModifiedEvent) {
        if (event.recipient.isLocalNumber) {
            updateProfileButton()
        }else { 
            homeViewModel.tryUpdateChannel()
            updateAdapter()
        }
    }

    fun updateAdapter(){
        homeAdapter.notifyDataSetChanged()
    }

    fun updateProfileButton() {
        binding.profileButton.root.publicKey = publicKey
        binding.profileButton.root.displayName = TextSecurePreferences.getProfileName(this)
        binding.profileButton.root.recycle()
        binding.profileButton.root.update(TextSecurePreferences.getProfileName(this))

        //New Line
        binding.navigationMenu.drawerProfileName.text = TextSecurePreferences.getProfileName(this)
        binding.navigationMenu.drawerProfileIcon.root.publicKey = publicKey
        binding.navigationMenu.drawerProfileIcon.root.displayName = TextSecurePreferences.getProfileName(this)
        binding.navigationMenu.drawerProfileIcon.root.recycle()
        binding.navigationMenu.drawerProfileIcon.root.update(TextSecurePreferences.getProfileName(this))
    }

    //New Line
    /*private fun launchSuccessLottieDialog() {
        val button = Button(this)
        button.text = "Claim BDX"
        button.setTextColor(Color.WHITE)
        button.isAllCaps=false
        val greenColor = ContextCompat.getColor(this, R.color.button_green)
        val backgroundColor = ContextCompat.getColor(this, R.color.animation_popup_background)
        button.backgroundTintList = ColorStateList.valueOf(greenColor)
        val dialog: LottieDialog = LottieDialog(this)
            .setAnimation(R.raw.airdrop_animation_dialog)
            .setAnimationRepeatCount(LottieDialog.INFINITE)
            .setAutoPlayAnimation(true)
            .setDialogBackground(backgroundColor)
            .setMessageColor(Color.WHITE)
            .addActionButton(button)
        dialog.show()
        button.setOnClickListener {
            callAirdropUrl()
            dialog.dismiss()
        }
    }
    private fun callAirdropUrl(){
        try {
            val url = "https://gleam.io/BT60O/bchat-launch-airdrop"
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, getString(R.string.cannot_open_url), Toast.LENGTH_LONG).show()
        }
    }*/
    //New Line App Update
    private fun checkUpdate() {
        val appUpdateInfoTask: Task<AppUpdateInfo> = appUpdateManager!!.appUpdateInfo
        appUpdateInfoTask.addOnSuccessListener { appUpdateInfo ->
            if (appUpdateInfo.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE
                && appUpdateInfo.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)
            ) {
                startUpdateFlow(appUpdateInfo)
            } else if (appUpdateInfo.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS) {
                startUpdateFlow(appUpdateInfo)
            }
        }
    }

    private fun startUpdateFlow(appUpdateInfo: AppUpdateInfo) {
        try {
            appUpdateManager!!.startUpdateFlowForResult(
                appUpdateInfo,
                AppUpdateType.IMMEDIATE,
                this,
                this.immediateAppUpdateRequestCode
            )
        } catch (e: IntentSender.SendIntentException) {
            e.printStackTrace()
        }
    }

    private fun setupToolbarInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.toolbar) { view, insets ->
            val statusBarHeight =
                insets.getInsets(WindowInsetsCompat.Type.statusBars()).top
            view.setPadding(0, statusBarHeight, 0, 0)
            insets
        }

        ViewCompat.setOnApplyWindowInsetsListener(binding.toolbarCall) { view, insets ->
            val statusBarHeight =
                insets.getInsets(WindowInsetsCompat.Type.statusBars()).top
            view.setPadding(0, statusBarHeight, 0, 0)
            insets
        }

        ViewCompat.setOnApplyWindowInsetsListener(binding.contentView) { view, insets ->
            val cutout = insets.getInsets(WindowInsetsCompat.Type.displayCutout())
            view.setPadding(cutout.left, 0, cutout.right, 0)
            insets
        }
    }

    @Deprecated("Deprecated in Java")
        override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        //New Line App Update
        if (requestCode == immediateAppUpdateRequestCode) {
            when (resultCode) {
                RESULT_CANCELED -> {
                    Toast.makeText(
                        applicationContext,
                        getString(R.string.update_canceled_by_user), Toast.LENGTH_LONG
                    ).show()
                    finish()
                }
                RESULT_OK -> {
                    Toast.makeText(
                        applicationContext,
                        getString(R.string.update_success),
                        Toast.LENGTH_LONG
                    ).show()
                }
                else -> {
                    Toast.makeText(
                        applicationContext,
                        getString(R.string.update_failed),
                        Toast.LENGTH_LONG
                    ).show()
                    checkUpdate()
                }
            }
        }

        /*val fragment = supportFragmentManager.findFragmentById(R.id.activity_home_frame_layout_container)
        if(fragment is ConversationFragmentV2) {
            fragment.onActivityResult(requestCode, resultCode, data)
        }*/
    }

     fun callLifeCycleScope(
        recyclerView: RecyclerView,
        mmsSmsDatabase: MmsSmsDatabase,
        globalSearchAdapter: GlobalSearchAdapter,
        publicKey: String,
        profileButton: ProfilePictureView,
        drawerProfileName: TextView,
        drawerProfileIcon: ProfilePictureView
    ) {
        lifecycleScope.launchWhenStarted {
            launch(Dispatchers.IO) {
                // Double check that the long poller is up
                (applicationContext as ApplicationContext).startPollingIfNeeded()
                // update things based on TextSecurePrefs (profile info etc)
                // Set up remaining components if needed
                pushRegistry.refresh(false)
                val userPublicKey = TextSecurePreferences.getLocalNumber(this@HomeActivity)
                if (userPublicKey != null) {
                    OpenGroupManager.startPolling()
                    JobQueue.shared.resumePendingJobs()
                }
                // Set up typing observer
                withContext(Dispatchers.Main) {
                    updateProfileButton(profileButton,drawerProfileName,drawerProfileIcon,publicKey)
                    TextSecurePreferences.events.filter { it == TextSecurePreferences.PROFILE_NAME_PREF }.collect {
                        updateProfileButton(profileButton,drawerProfileName,drawerProfileIcon,publicKey)
                    }
                }
            }
            // monitor the global search VM query
//            launch {
//                globalSearchInputLayout.query
//                    .onEach(globalSearchViewModel::postQuery)
//                    .collect()
//            }
            // Get group results and display them
            launch {
                globalSearchViewModel.result.collect { result ->
                    val contactAndGroupList =
                        result.contacts.map { GlobalSearchAdapter.Model.Contact(it) } +
                                result.threads.map { GlobalSearchAdapter.Model.GroupConversation(it) }

                    val contactResults = contactAndGroupList.toMutableList()

                    if (contactResults.isEmpty()) {
                        contactResults.add(
                            GlobalSearchAdapter.Model.SavedMessages(
                                publicKey
                            )
                        )
                    }

                    val userIndex =
                        contactResults.indexOfFirst { it is GlobalSearchAdapter.Model.Contact && it.contact.bchatID == publicKey }
                    if (userIndex >= 0) {
                        contactResults[userIndex] =
                            GlobalSearchAdapter.Model.SavedMessages(publicKey)
                    }

                    if (contactResults.isNotEmpty()) {
                        contactResults.add(
                            0,
                            GlobalSearchAdapter.Model.Header(R.string.global_search_contacts_groups)
                        )
                    }

                    val unreadThreadMap = result.messages
                        .groupBy { it.threadId }.keys.associateWith {
                            mmsSmsDatabase.getUnreadCount(
                                it
                            )
                        }

                    val messageResults: MutableList<GlobalSearchAdapter.Model> = result.messages
                        .map { messageResult ->
                            GlobalSearchAdapter.Model.Message(
                                messageResult,
                                unreadThreadMap[messageResult.threadId] ?: 0
                            )
                        }.toMutableList()

                    if (messageResults.isNotEmpty()) {
                        messageResults.add(
                            0,
                            GlobalSearchAdapter.Model.Header(R.string.NotificationChannel_group_messages)
                        )
                    }

                    val newData = contactResults + messageResults
                    globalSearchAdapter.setNewData(result.query, newData)
                }
            }
        }
    }
    fun replaceFragment(newFragment: Fragment, stackName: String?, extras: Bundle?) {
/*        if (extras != null) {
            newFragment.arguments = extras
        }
        supportFragmentManager
            .beginTransaction()
            .replace(R.id.activity_home_frame_layout_container, newFragment)
            .addToBackStack(stackName)
            .commit()*/
    }

    private fun updateProfileButton(
        profileButton: ProfilePictureView,
        drawerProfileName: TextView,
        drawerProfileIcon: ProfilePictureView,
        publicKey: String
    ) {
        profileButton.publicKey = publicKey
        profileButton.displayName = TextSecurePreferences.getProfileName(this)
        profileButton.recycle()
        profileButton.update(TextSecurePreferences.getProfileName(this))

        //New Line
        drawerProfileName.text = TextSecurePreferences.getProfileName(this)
        drawerProfileIcon.publicKey = publicKey
        drawerProfileIcon.displayName = TextSecurePreferences.getProfileName(this)
        drawerProfileIcon.recycle()
        drawerProfileIcon.update(TextSecurePreferences.getProfileName(this))
    }

    private fun passGlobalSearchAdapterModelSavedMessagesValue(address: Address) {
        val intent = Intent(this, ConversationActivityV2::class.java)
        intent.putExtra(ConversationActivityV2.ADDRESS,address)
        startActivity(intent)
    }

    private fun passGlobalSearchAdapterModelContactValue(address: Address) {
        val intent = Intent(this, ConversationActivityV2::class.java)
        intent.putExtra(ConversationActivityV2.ADDRESS,address)
        startActivity(intent)
    }

    private fun passGlobalSearchAdapterModelGroupConversationValue(threadId: Long) {
        val extras = Bundle()
        val intent = Intent(this, ConversationActivityV2::class.java)
        extras.putLong(ConversationActivityV2.THREAD_ID,threadId)
        intent.putExtras(extras)
        startActivity(intent)
    }

    private fun passGlobalSearchAdapterModelMessageValue(
        threadId: Long,
        timestamp: Long,
        author: Address
    ) {
        val extras = Bundle()
        extras.putLong(ConversationActivityV2.THREAD_ID,threadId)
        extras.putLong(ConversationActivityV2.SCROLL_MESSAGE_ID,timestamp)
        extras.putParcelable(ConversationActivityV2.SCROLL_MESSAGE_AUTHOR,author)
        val intent = Intent(this, ConversationActivityV2::class.java)
        intent.putExtras(extras)
        startActivity(intent)
    }

    private val swipeHelper = ItemTouchHelper(object : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT) {
        override fun onMove(
            recyclerView: RecyclerView,
            viewHolder: RecyclerView.ViewHolder,
            target: RecyclerView.ViewHolder
        ) = true

        override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
            val position = viewHolder.adapterPosition
            val thread =homeAdapter.data[position]
            deleteConversation(thread, position)
        }

        override fun onChildDraw(
            c: Canvas,
            recyclerView: RecyclerView,
            viewHolder: RecyclerView.ViewHolder,
            dX: Float,
            dY: Float,
            actionState: Int,
            isCurrentlyActive: Boolean
        ) {
            val deleteIcon = ResourcesCompat.getDrawable(resources, R.drawable.ic_delete_24, null)
            deleteIcon ?: return
            val textMargin = resources.getDimension(R.dimen.fab_margin).roundToInt()
            val top = viewHolder.itemView.top + (viewHolder.itemView.bottom - viewHolder.itemView.top) / 2 - deleteIcon.intrinsicHeight / 2
            val width = viewHolder.itemView.right
            deleteIcon.bounds = Rect(
                width - textMargin - deleteIcon.intrinsicWidth,
                top,
                width - textMargin,
                top + deleteIcon.intrinsicHeight
            )
            if (dX < 0) deleteIcon.draw(c)
            super.onChildDraw(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive)
        }
    })

    private fun updateAdapter(highlightItemPos: Int) {
        adapter = NavigationRVAdapter(items, highlightItemPos)
        binding.navigationMenu.navigationRv.adapter = adapter
        adapter.notifyDataSetChanged()
    }

    private fun showPrivacySettings() {
        Intent(this, PrivacySettingsActivity::class.java).also {
            push(it)
        }
    }

    private fun showNotificationSettings() {
        Intent(this, NotificationSettingsActivity::class.java).also {
            push(it)
        }
    }

    private fun onConversationClick(threadId: Long) {
        val extras = Bundle()
        extras.putLong(ConversationActivityV2.THREAD_ID, threadId)
        val intent = Intent(this, ConversationActivityV2::class.java)
        intent.putExtras(extras)
        startActivity(intent)
    }

    private fun openSettings() {
        Intent(this, MyAccountActivity::class.java).also {
            it.putExtra(MyAccountActivity.extraStartDestination, MyAccountScreens.SettingsScreen.route)
            startActivity(it)
        }
        Handler(Looper.getMainLooper()).postDelayed({
            binding.drawerLayout.closeDrawer(GravityCompat.END)
        }, 200)
    }

    private fun setupHeaderImage() {
        val isDayUiMode = UiModeUtilities.isDayUiMode(this)
        val headerTint = if (isDayUiMode) R.color.black else R.color.white
        binding.bchatHeaderImage.setTextColor(
            ContextCompat.getColor(
                this,
                headerTint
            )
        )
    }

    override fun onConversationClick(thread : ThreadRecord) {
        onConversationClick(thread.threadId)
    }

    override fun onLongConversationClick(thread : ThreadRecord, view : View, position: Int, touchX: Float, touchY: Float) {
        Log.d("HomeMenuDebug", "onLongConversationClick called, touch=($touchX,$touchY)")
        val recipient = thread.recipient
        val menu = MenuBuilder(this)
        menuInflater.inflate(R.menu.menu_conversation_v2, menu)
        val item : MenuItem= menu.findItem(R.id.menu_delete)
        val s=SpannableString(getString(R.string.delete))
        s.setSpan(ForegroundColorSpan(this.getColor(R.color.red)), 0, s.length, 0)
        item.setTitle(s)
        with(menu) {
            if (recipient.isGroupRecipient && !recipient.isLocalNumber) {
                findItem(R.id.menu_details).setVisible(false)
                findItem(R.id.menu_unblock).setVisible(false)
                findItem(R.id.menu_block).setVisible(false)
            } else if(recipient.isLocalNumber){
                findItem(R.id.menu_details).setVisible(false)
                findItem(R.id.menu_unblock).setVisible(false)
                findItem(R.id.menu_block).setVisible(false)
            }else{
                findItem(R.id.menu_details).setVisible(true)
                findItem(R.id.menu_unblock).setVisible(recipient.isBlocked)
                findItem(R.id.menu_block).setVisible(!recipient.isBlocked)
            }

            findItem(R.id.menu_unmute_notifications).setVisible(recipient.isMuted && !recipient.isLocalNumber)
            findItem(R.id.menu_mute_notifications).setVisible(!recipient.isMuted && !recipient.isLocalNumber)
            findItem(R.id.menu_notification_settings).setVisible(recipient.isGroupRecipient && !recipient.isMuted && isSecretGroupIsActive(recipient))
            findItem(R.id.menu_mark_read).setVisible(thread.unreadCount > 0)
            findItem(R.id.menu_pin).setVisible(!thread.isPinned)
            findItem(R.id.menu_unpin).setVisible(thread.isPinned)
            findItem(R.id.menu_archive_chat).setVisible(true)
        }

        // Show the menu as a dropdown anchored to the long-pressed row. It drops below the row when
        // there is room; otherwise it is shown above the row. Its height is always bounded by the
        // space available inside the chat list area, so it never grows over the views above (e.g.
        // the global search box) nor past the bottom of the screen.
        val menuAdapter = MenuAdapter(menu, layoutInflater, true, androidx.appcompat.R.layout.abc_popup_menu_item_layout)
        menuAdapter.setForceShowIcon(true)
        showChatOptionsMenu(menuAdapter, view, thread, position)
    }

    private fun showChatOptionsMenu(menuAdapter: MenuAdapter, anchor: View, thread: ThreadRecord, position: Int) {
        chatOptionsPopup?.dismiss()

        var maxItemWidth = 0
        for (i in 0 until menuAdapter.count) {
            val itemView = menuAdapter.getView(i, null, null)
            itemView.layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            itemView.measure(
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
            )
            maxItemWidth = maxOf(maxItemWidth, itemView.measuredWidth)
        }

        val screenWidth = resources.displayMetrics.widthPixels
        val density = resources.displayMetrics.density
        val menuItemHeight = (48f * density).roundToInt()
        val estimatedPopupHeight = menuAdapter.count * menuItemHeight + (4f * density).roundToInt()

        // The menu is bounded to the chat list area: everything above it is the header / search box.
        val listLocation = IntArray(2)
        binding.recyclerView.getLocationOnScreen(listLocation)
        val contentTop = listLocation[1]
        val contentBottom = listLocation[1] + binding.recyclerView.height

        val rowLocation = IntArray(2)
        anchor.getLocationOnScreen(rowLocation)
        val rowLeft = rowLocation[0]
        val rowRight = rowLeft + anchor.width
        val rowTop = rowLocation[1]
        val rowBottom = rowTop + anchor.height

        val spaceBelow = contentBottom - rowBottom
        val spaceAbove = rowTop - contentTop
        val chatHeight = (contentBottom - contentTop).coerceAtLeast(0)

        // Choose where to place the menu and how tall it can be. The menu is kept inside the chat
        // list area so it never overlaps the header / search box above or the bottom of the screen.
        val popupHeight: Int
        val popupTop: Int
        when {
            estimatedPopupHeight <= spaceBelow -> {
                popupHeight = estimatedPopupHeight
                popupTop = rowBottom
            }
            estimatedPopupHeight <= spaceAbove -> {
                popupHeight = estimatedPopupHeight
                popupTop = rowTop - popupHeight
            }
            else -> {
                // Not enough room on either side (e.g. landscape). Use the full height of the chat
                // list area, centered on it, so the menu uses all the available space.
                popupHeight = minOf(estimatedPopupHeight, chatHeight)
                popupTop = contentTop + (chatHeight - popupHeight) / 2
            }
        }

        val menuWidth = maxItemWidth.coerceIn(0, screenWidth)
        val popupLeft = (rowRight - menuWidth).coerceIn(0, screenWidth - menuWidth)

        val listPopup = ListPopupWindow(this, null, androidx.appcompat.R.attr.popupMenuStyle)
        listPopup.setAnchorView(anchor)
        listPopup.setAdapter(menuAdapter)
        listPopup.setContentWidth(menuWidth)
        listPopup.setHeight(popupHeight)
        listPopup.setHorizontalOffset(popupLeft - rowLeft)
        listPopup.setVerticalOffset(popupTop - rowBottom)

        Log.d("HomeMenuDebug", "maxItemWidth=$menuWidth spaceBelow=$spaceBelow spaceAbove=$spaceAbove chatHeight=$chatHeight count=${menuAdapter.count} popupHeight=$popupHeight popupTop=$popupTop rowScreen=$rowLeft,$rowTop")
        listPopup.setOnItemClickListener { _, _, itemPosition, _ ->
            val selectedItem = menuAdapter.getItem(itemPosition)
            listPopup.dismiss()
            handlePopUpMenuClickListener(selectedItem, thread, position)
        }
        listPopup.show()

        chatOptionsPopup = listPopup
        chatOptionsAnchor = anchor
        chatOptionsMenuAdapter = menuAdapter
        chatOptionsThread = thread
        chatOptionsPosition = position
    }

    private fun repositionChatOptionsMenu() {
        val popup = chatOptionsPopup ?: return
        val adapter = chatOptionsMenuAdapter ?: return
        val thread = chatOptionsThread ?: return
        val position = chatOptionsPosition
        if (!popup.isShowing) return

        popup.dismiss()

        // The view hierarchy is re-laid out after the configuration change, so wait for the new
        // layout before re-showing, otherwise the popup would use stale coordinates and could end
        // up off-screen (e.g. portrait -> landscape). When the long-pressed row scrolled off-screen
        // after the rotation (the chat list is shorter in landscape), the menu is shown centered on
        // the chat list area instead, so it never disappears.
        binding.root.viewTreeObserver.addOnGlobalLayoutListener(object : ViewTreeObserver.OnGlobalLayoutListener {
            override fun onGlobalLayout() {
                binding.root.viewTreeObserver.removeOnGlobalLayoutListener(this)
                if (isFinishing) return
                val anchor = resolveChatOptionsAnchor() ?: binding.recyclerView
                if (anchor.isAttachedToWindow) {
                    showChatOptionsMenu(adapter, anchor, thread, position)
                }
            }
        })
    }

    private fun resolveChatOptionsAnchor(): View? {
        val rowView = binding.recyclerView.findViewHolderForAdapterPosition(chatOptionsPosition)?.itemView
        if (rowView != null && rowView.isAttachedToWindow) {
            chatOptionsAnchor = rowView
            return rowView
        }
        val current = chatOptionsAnchor
        if (current != null && current.isAttachedToWindow) {
            return current
        }
        chatOptionsAnchor = null
        return null
    }

    override fun showMessageRequests() {
        Intent(this, MyAccountActivity::class.java).also {
            it.putExtra(MyAccountActivity.extraStartDestination, MyAccountScreens.MessageRequestsScreen.route)
            resultLauncher.launch(it)
        }
    }

    override fun hideMessageRequests() {
        val dialog = AlertDialog.Builder(this, R.style.BChatAlertDialog_New)
            .setTitle(R.string.hide_message_request)
            .setMessage(R.string.message_requests_hidden_info)
            .setPositiveButton(R.string.yes) { _, _ ->
               textSecurePreferences.setHasHiddenMessageRequests()
                homeViewModel.tryUpdateChannel()
            }
            .setNegativeButton(R.string.no) { _, _ ->
                // Do nothing
            }.show()

        //SteveJosephh21
        val message: TextView = dialog.findViewById(android.R.id.message)
        val messageFace: Typeface= Typeface.createFromAsset(this.assets, "fonts/open_sans_medium.ttf")
        message.typeface = messageFace
    }

    private var resultLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val extras = Bundle()
            extras.putLong(ConversationActivityV2.THREAD_ID, result.data!!.getLongExtra(ConversationActivityV2.THREAD_ID,-1))
            val intent = Intent(this, ConversationActivityV2::class.java)
            intent.putExtras(extras)
            startActivity(intent)
        }
    }

    override fun openNewConversationChat() {
        val intent = Intent(this, NewChatConversationActivity::class.java)
        createNewPrivateChatResultLauncher.launch(intent)
    }

    private var createNewPrivateChatResultLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            when(result.data!!.getIntExtra(ConversationActivityV2.ACTIVITY_TYPE,1)){
                1 -> { //New Chat
                    val extras = Bundle()
                    extras.putParcelable(ConversationActivityV2.ADDRESS,result.data!!.parcelable(ConversationActivityV2.ADDRESS))
                    extras.putLong(ConversationActivityV2.THREAD_ID, result.data!!.getLongExtra(ConversationActivityV2.THREAD_ID,-1))
                    extras.putParcelable(ConversationActivityV2.URI,result.data!!.parcelable(ConversationActivityV2.URI))
                    extras.putString(ConversationActivityV2.TYPE,result.data!!.getStringExtra(ConversationActivityV2.TYPE))
                    extras.putString(ConversationActivityV2.BNS_NAME,result.data!!.getStringExtra(ConversationActivityV2.BNS_NAME))
                    val intent = Intent(this, ConversationActivityV2::class.java)
                    intent.putExtras(extras)
                    startActivity(intent)
                }
                2 -> { // Secret Group
                    createNewSecretGroup()
                }
                3 -> { // Social Group
                    joinSocialGroup()
                }
                4 -> { // Note to Self
                    val recipient = Recipient.from(this, Address.fromSerialized(hexEncodedPublicKey), false)
                    passGlobalSearchAdapterModelContactValue(recipient.address)
                }
                5 -> { // Invite a Friend
                    sendInvitation(hexEncodedPublicKey)
                }
                6 -> { // Individual Conversation
                    val extras = Bundle()
                    extras.putParcelable(ConversationActivityV2.ADDRESS,result.data!!.parcelable(ConversationActivityV2.ADDRESS))
                    val intent = Intent(this, ConversationActivityV2::class.java)
                    intent.putExtras(extras)
                    startActivity(intent)
                }
                else -> return@registerForActivityResult
            }
        }
    }

    override fun createNewSecretGroup() {
        val intent = Intent(this, NewGroupConversationActivity::class.java).apply {
            putExtra(NewGroupConversationActivity.EXTRA_DESTINATION, NewGroupConversationType.SecretGroup.destination)
        }
        createClosedGroupActivityResultLauncher.launch(intent)
    }

    private var createClosedGroupActivityResultLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val extras = Bundle()
            extras.putLong(ConversationActivityV2.THREAD_ID, result.data!!.getLongExtra(ConversationActivityV2.THREAD_ID,-1))
            extras.putParcelable(ConversationActivityV2.ADDRESS,result.data!!.parcelable(ConversationActivityV2.ADDRESS))
            val intent = Intent(this, ConversationActivityV2::class.java)
            intent.putExtras(extras)
            startActivity(intent)
        }
        if (result.resultCode == CreateClosedGroupActivity.closedGroupCreatedResultCode) {
            openNewConversationChat()
        }
    }

    override fun joinSocialGroup() {
        val intent = Intent(this, NewGroupConversationActivity::class.java).apply {
            putExtra(NewGroupConversationActivity.EXTRA_DESTINATION, NewGroupConversationType.PublicGroup.destination)
        }
        joinPublicChatNewActivityResultLauncher.launch(intent)
    }

    private var joinPublicChatNewActivityResultLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val extras = Bundle()
            extras.putLong(
                ConversationActivityV2.THREAD_ID,
                result.data!!.getLongExtra(ConversationActivityV2.THREAD_ID, -1)
            )
            extras.putParcelable(
                ConversationActivityV2.ADDRESS,
                result.data!!.parcelable(ConversationActivityV2.ADDRESS)
            )
            val intent = Intent(this, ConversationActivityV2::class.java)
            intent.putExtras(extras)
            startActivity(intent)
        }
    }

    private fun toolBarCall() {
        Intent(this, WebRTCComposeActivity::class.java).also {
            push(it)
        }
    }

    private fun sendInvitation(hexEncodedPublicKey:String) {
        val intent = Intent()
        intent.action = Intent.ACTION_SEND
        val deepLink = Uri.Builder()
            .scheme("https")
            .authority("beldex.io")
            .appendPath("chat")
            .appendQueryParameter(ConversationActivityV2.DEEP_LINK_ADDRESS_PARAM, hexEncodedPublicKey)
            .build()
            .toString()
        val invitation = getString(R.string.invitation_msg, deepLink)
        intent.putExtra(Intent.EXTRA_TEXT, invitation)
        intent.type = "text/plain"
        val chooser = Intent.createChooser(intent, getString(R.string.activity_settings_invite_button_title))
        startActivity(chooser)
    }


    private fun showAbout() {
        Intent(this, MyAccountActivity::class.java).also {
            it.putExtra(MyAccountActivity.extraStartDestination, MyAccountScreens.AboutScreen.route)
            startActivity(it)
        }
    }

    private fun help() {
        val intent = Intent(Intent.ACTION_SENDTO)
        intent.data = Uri.parse("mailto:") // only email apps should handle this
        intent.putExtra(Intent.EXTRA_EMAIL, arrayOf("support@beldex.io"))
        intent.putExtra(Intent.EXTRA_SUBJECT, "")
        startActivity(intent)
    }

    private fun showSeed() {
        Intent(this, MyAccountActivity::class.java).also {
            it.putExtra(MyAccountActivity.extraStartDestination, MyAccountScreens.RecoverySeedScreen.route)
            startActivity(it)
        }
    }

    private fun showChooseLanguage() {
        Intent(this, MyAccountActivity::class.java).also {
            it.putExtra(MyAccountActivity.extraStartDestination, MyAccountScreens.LanguageChooseScreen.route)
            startActivity(it)
        }
    }

    private fun handlePopUpMenuClickListener(item: MenuItem, thread: ThreadRecord, position : Int) {
        when (item.itemId) {
            R.id.menu_details -> {
                val userDetailsBottomSheet = UserDetailsBottomSheet()
                val bundle = bundleOf(
                    UserDetailsBottomSheet.ARGUMENT_PUBLIC_KEY to thread.recipient.address.toString(),
                    UserDetailsBottomSheet.ARGUMENT_THREAD_ID to thread.threadId
                )
                userDetailsBottomSheet.arguments = bundle
                userDetailsBottomSheet.show(supportFragmentManager, UserDetailsBottomSheet.TAG)
            }
            R.id.menu_pin -> {
                setConversationPinned(thread.threadId, true)
            }
            R.id.menu_unpin -> {
                setConversationPinned(thread.threadId, false)
            }
            R.id.menu_block -> {
                if (!thread.recipient.isBlocked) {
                    blockConversation(thread, position)
                }
            }
            R.id.menu_unblock -> {
                if (thread.recipient.isBlocked) {
                    unblockConversation(thread, position)
                }
            }
            R.id.menu_mute_notifications -> {
                setConversationMuted(thread, true, position)
            }
            R.id.menu_unmute_notifications -> {
                setConversationMuted(thread, false, position)
            }
            R.id.menu_notification_settings -> {
                val dialog = ConversationActionDialog()
                dialog.apply {
                    arguments = Bundle().apply {
                        putInt(ConversationActionDialog.EXTRA_ARGUMENT_3, thread.recipient.notifyType)
                        putSerializable(ConversationActionDialog.EXTRA_THREAD_RECORD, thread)
                        putSerializable(ConversationActionDialog.EXTRA_DIALOG_TYPE, HomeDialogType.NotificationSettings)
                        putInt(ConversationActionDialog.EXTRA_THREAD_POSITION, position)
                    }
                    setListener(this@HomeActivity)
                }
                dialog.show(supportFragmentManager, ConversationActionDialog.TAG)
            }
            R.id.menu_mark_read -> {
                markAllAsRead(thread)
            }
            R.id.menu_delete -> {
                deleteConversation(thread, position)
            }
            R.id.menu_archive_chat ->{
                archiveConversation(thread)
            }
            else -> Unit
        }
    }

    private fun blockConversation(thread : ThreadRecord, position : Int) {
        val blockDialog = ConversationActionDialog()
        blockDialog.apply {
            arguments = Bundle().apply {
                putSerializable(ConversationActionDialog.EXTRA_THREAD_RECORD, thread)
                putSerializable(ConversationActionDialog.EXTRA_DIALOG_TYPE, HomeDialogType.BlockUser)
                putInt(ConversationActionDialog.EXTRA_THREAD_POSITION, position)
            }
            setListener(this@HomeActivity)
        }
        blockDialog.show(supportFragmentManager, ConversationActionDialog.TAG)
    }

    private fun unblockConversation(thread : ThreadRecord, position : Int) {
        val unBlockDialog = ConversationActionDialog()
        unBlockDialog.apply {
            arguments = Bundle().apply {
                putSerializable(ConversationActionDialog.EXTRA_THREAD_RECORD, thread)
                putSerializable(ConversationActionDialog.EXTRA_DIALOG_TYPE, HomeDialogType.UnblockUser)
                putInt(ConversationActionDialog.EXTRA_THREAD_POSITION, position)
            }
            setListener(this@HomeActivity)
        }
        unBlockDialog.show(supportFragmentManager, ConversationActionDialog.TAG)
    }

    private fun setConversationMuted(thread : ThreadRecord, isMuted : Boolean, position : Int) {
        if (!isMuted) {
            lifecycleScope.launch(Dispatchers.IO) {
                recipientDatabase.setMuted(thread.recipient, 0)
                withContext(Dispatchers.Main) {
                    binding.recyclerView.adapter!!.notifyItemChanged(position)
                }
            }
        } else {
            val dialog = ConversationActionDialog()
            dialog.apply {
                arguments = Bundle().apply {
                    putSerializable(ConversationActionDialog.EXTRA_ARGUMENT_3, thread.recipient.mutedUntil)
                    putSerializable(ConversationActionDialog.EXTRA_DIALOG_TYPE, HomeDialogType.MuteChat)
                    putSerializable(ConversationActionDialog.EXTRA_THREAD_RECORD, thread)
                    putInt(ConversationActionDialog.EXTRA_THREAD_POSITION, position)
                }
                setListener(this@HomeActivity)
            }
            dialog.show(supportFragmentManager, ConversationActionDialog.TAG)
        }
    }

    private fun setNotifyType(thread: ThreadRecord, newNotifyType: Int) {
        lifecycleScope.launch(Dispatchers.IO) {
            recipientDatabase.setNotifyType(thread.recipient, newNotifyType)
            withContext(Dispatchers.Main) {
                binding.recyclerView.adapter!!.notifyDataSetChanged()
            }
        }
    }

    private fun setConversationPinned(
        threadId: Long,
        pinned: Boolean
    ) {
        lifecycleScope.launch(Dispatchers.IO) {
            threadDb.setPinned(threadId, pinned)
            homeViewModel.tryUpdateChannel()
        }
    }

    private fun markAllAsRead(thread: ThreadRecord) {
        ThreadUtils.queue {
            threadDb.markAllAsRead(thread.threadId, thread.recipient.isOpenGroupRecipient)
        }
    }

    private fun deleteConversation(thread: ThreadRecord, position : Int) {
        val recipient = thread.recipient
        val message = if (recipient.isGroupRecipient) {
            val group = groupDb.getGroup(recipient.address.toString()).orNull()
            if (group != null && group.admins.map { it.toString() }
                    .contains(TextSecurePreferences.getLocalNumber(this))) {
                resources.getString(R.string.group_delete_confirmation_message)
            } else {
                resources.getString(R.string.ConversationActivity_are_you_sure_you_want_to_leave_this_group)
            }
        } else {
            resources.getString(R.string.activity_home_delete_conversation_dialog_message)
        }
        val deleteConversation = ConversationActionDialog()
        deleteConversation.apply {
            arguments = Bundle().apply {
                putSerializable(ConversationActionDialog.EXTRA_THREAD_RECORD, thread)
                putString(ConversationActionDialog.EXTRA_ARGUMENT_1, message)
                putInt(ConversationActionDialog.EXTRA_THREAD_POSITION, position)
                putSerializable(ConversationActionDialog.EXTRA_DIALOG_TYPE, HomeDialogType.DeleteChat)
            }
            setListener(this@HomeActivity)
        }
        deleteConversation.show(supportFragmentManager, ConversationActionDialog.TAG)
    }

    private fun archiveConversation(thread : ThreadRecord){
        val threadID = thread.threadId
        DatabaseComponent.get(this).bchatJobDatabase()
            .cancelPendingMessageSendJobs(threadID)
        lifecycleScope.launch(Dispatchers.IO) {
            threadDb.setThreadArchived(threadID)
            ArchiveChatCountRepository.updateArchiveCount(threadDb.archivedConversationList.count)
        }
    }

    private fun showArchiveChats(){
        Intent(this, ArchiveChatActivity::class.java).also {
            startActivity(it)
        }
    }

    private fun updateEmptyState() {
        val threadCount = binding.recyclerView.adapter!!.itemCount

        binding.emptyStateContainer.isVisible =
            threadCount == 0 &&
                    binding.recyclerView.isVisible &&
                    threadDb.archivedConversationList.count == 0

        binding.emptyStateContainerText.isVisible =
            threadCount == 0 &&
                    binding.recyclerView.isVisible &&
                    threadDb.archivedConversationList.count == 0

        val isDayUiMode = UiModeUtilities.isDayUiMode(this)
        val isLandscape =
            resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

        val imageRes = when {
            isLandscape && isDayUiMode -> R.drawable.doodle_white_land
            isLandscape && !isDayUiMode -> R.drawable.doodle_dark_land
            !isLandscape && isDayUiMode -> R.drawable.ic_doodle_3_2
            else -> R.drawable.ic_doodle_3_1
        }

        binding.emptyStateImageView.setImageResource(imageRes)
    }

    private fun registerObservers() {
        val buildingPathsReceiver : BroadcastReceiver=object : BroadcastReceiver() {

            override fun onReceive(context : Context, intent : Intent) {
                handleBuildingPathsEvent()
            }
        }
        broadcastReceivers.add(buildingPathsReceiver)
        LocalBroadcastManager.getInstance(this)
            .registerReceiver(buildingPathsReceiver, IntentFilter("buildingPaths"))
        val pathsBuiltReceiver : BroadcastReceiver=object : BroadcastReceiver() {

            override fun onReceive(context : Context, intent : Intent) {
                handlePathsBuiltEvent()
            }
        }
        broadcastReceivers.add(pathsBuiltReceiver)
        LocalBroadcastManager.getInstance(this)
            .registerReceiver(pathsBuiltReceiver, IntentFilter("pathsBuilt"))
    }

    private fun handleBuildingPathsEvent() { update() }
    private fun handlePathsBuiltEvent() { update() }

    private fun update() {
        val hasPaths = OnionRequestAPI.selectedHopPaths.isNotEmpty()
        val isOnline = CheckOnline.isOnline(this)
        val isDirectMode = TextSecurePreferences.getOnionRequestPathCount(this) == 0 ||
                !OnionRequestAPI.isOnionRoutingEnabled
        val shouldShowWarning = !isDirectMode && !hasPaths && !isOnline
        val newVisibility =
            if (shouldShowWarning) View.VISIBLE else View.GONE
        if (binding.hopsWarningLayout.visibility != newVisibility) {
            binding.hopsWarningLayout.visibility = newVisibility
        }
    }

    private fun isSecretGroupIsActive(recipient: Recipient):Boolean {
        return if (recipient.isClosedGroupRecipient) {
            val group = getGroup(recipient)
            val isActive = (group?.isActive == true)
            isActive
        } else {
            true
        }
    }
    fun getGroup(recipient: Recipient): GroupRecord? = groupDb.getGroup(recipient.address.toGroupString()).orNull()

    private fun setupCallActionBar() {
        val startTimeNew = callViewModel.callStartTime
        if (startTimeNew == -1L) {
            binding.toolbarCall.isVisible = false
        } else {
            binding.toolbarCall.isVisible = true
            uiJob = lifecycleScope.launch {
                launch {
                    while (isActive) {
                        val startTime = callViewModel.callStartTime
                        if (startTime == -1L) {
                            binding.toolbarCall.isVisible = false
                        } else {
                            binding.toolbarCall.isVisible = true
                            binding.callDurationCall.text = DurationFormatUtils.formatDuration(
                                System.currentTimeMillis() - startTime,
                                callDurationFormat
                            )
                        }

                        delay(1_000)
                    }
                }
            }
        }
        binding.hanUpCall.setOnClickListener {
            this.startService(WebRtcCallService.hangupIntent(this))
            binding.toolbarCall.isVisible = false
            Toast.makeText(this, getString(R.string.call_ended), Toast.LENGTH_SHORT).show()
        }
        binding.toolbarCall.setOnClickListener {
            toolBarCall()
        }
    }



    override fun handleSeedReminderViewContinueButtonTapped() {
        val intent = Intent(this, SeedActivity::class.java)
        show(intent)
    }

    fun sendMessageToSupport() {
        val recipient = Recipient.from(this, Address.fromSerialized(reportIssueBChatID), false)
        val extras = Bundle()
        extras.putParcelable(ConversationActivityV2.ADDRESS, recipient.address)
        val existingThread =
            DatabaseComponent.get(this).threadDatabase().getThreadIdIfExistsFor(recipient)
        extras.putLong(ConversationActivityV2.THREAD_ID, existingThread)
        extras.putParcelable(ConversationActivityV2.URI, intent.data)
        extras.putString(ConversationActivityV2.TYPE, intent.type)
        val intent = Intent(this, ConversationActivityV2::class.java)
        intent.putExtras(extras)
        startActivity(intent)
    }

    override fun onDestroy() {
        EventBus.getDefault().unregister(this@HomeActivity)

        //Wallet
        Timber.d("onDestroy")
        dismissProgressDialog()
        //Important
        //unregisterDetachReceiver()
        //Ledger.disconnect()
        networkChangedReceiver?.unregister(this)
        networkChangedReceiver = null
        val broadcastReceiver = this.broadcastReceiver
        if (broadcastReceiver != null) {
            LocalBroadcastManager.getInstance(this).unregisterReceiver(broadcastReceiver)
        }
        //PathStatus
        for (receiver in broadcastReceivers) {
            LocalBroadcastManager.getInstance(this).unregisterReceiver(receiver)
        }
        super.onDestroy()
    }


    override fun callConversationFragmentV2(address: Address, threadId: Long) {
        val extras = Bundle()
        extras.putParcelable(ConversationActivityV2.ADDRESS,address)
        extras.putLong(ConversationActivityV2.THREAD_ID,threadId)
        val intent = Intent(this, ConversationActivityV2::class.java)
        intent.putExtras(extras)
        startActivity(intent)
    }

    fun playVoiceMessageAtIndexIfPossible(indexInAdapter: Int) {
        /*val fragment = supportFragmentManager.findFragmentById(R.id.activity_home_frame_layout_container)
        if(fragment is ConversationFragmentV2) {
            fragment.playVoiceMessageAtIndexIfPossible(indexInAdapter)
        }*/
    }

    override fun getSystemService(name: String): Any? {
        if (name == ActivityDispatcher.SERVICE) {
            return this
        }
        return super.getSystemService(name)
    }


    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (!::binding.isInitialized) return
        updateEmptyState()
        val wasDrawerOpen = binding.drawerLayout.isDrawerVisible(GravityCompat.END)
        updateDrawerWidth()
        repositionChatOptionsMenu()
        if (wasDrawerOpen) {
            binding.navigationMenu.menuContainer.post {
                binding.drawerLayout.openDrawer(GravityCompat.END)
            }
        }
    }

    private fun updateDrawerWidth() {
        binding.navigationMenu.menuContainer.post {
            val params = binding.navigationMenu.menuContainer.layoutParams as DrawerLayout.LayoutParams
            val isLandscape = resources.configuration.orientation == ORIENTATION_LANDSCAPE
            val density = resources.displayMetrics.density
            val screenWidth = resources.displayMetrics.widthPixels
            val drawerWidthFactor = when {
                isLandscape -> 0.4f
                screenWidth >= 600 * density -> 0.25f
                else -> 0.7f
            }
            params.width = (screenWidth * drawerWidthFactor).toInt()
            binding.navigationMenu.menuContainer.layoutParams = params
        }
    }

    override fun onResume() {
        super.onResume()
        Timber.d("onResume()-->")
        val appSettingLanguage = findBestMatchingLocaleForLanguage(getLanguage(this))
        TextSecurePreferences.setDeviceLanguage(this, appSettingLanguage?.language)
        updateDrawerWidth()
        if (binding.drawerLayout.isDrawerVisible(GravityCompat.END)) {
            binding.drawerLayout.closeDrawer(GravityCompat.END, false)
        }
        //Important
        //if (!Ledger.isConnected()) attachLedger()
        if(!CheckOnline.isOnline(this)){
            Toast.makeText(this,getString(R.string.please_check_your_internet_connection),Toast.LENGTH_SHORT).show()
        }
        setupCallActionBar()
        swipeHelper.attachToRecyclerView(null)
        swipeHelper.attachToRecyclerView(binding.recyclerView)
        ApplicationContext.getInstance(this).messageNotifier.setHomeScreenVisible(false)
        if (TextSecurePreferences.getLocalNumber(this) == null) {
            return; } // This can be the case after a secondary device is auto-cleared
        IdentityKeyUtil.checkUpdate(this)
        binding.profileButton.root.recycle() // clear cached image before update tje profilePictureView
        binding.profileButton.root.update(TextSecurePreferences.getProfileName(this))

        binding.navigationMenu.drawerProfileIcon.root.recycle()
        binding.navigationMenu.drawerProfileIcon.root.update(TextSecurePreferences.getProfileName(this))

        if (TextSecurePreferences.getConfigurationMessageSynced(this)) {
            lifecycleScope.launch(Dispatchers.IO) {
                ConfigurationMessageUtilities.syncConfigurationIfNeeded(this@HomeActivity)
            }
        }
        if (TextSecurePreferences.isUnBlocked(this)) {
            homeAdapter.notifyDataSetChanged()
            TextSecurePreferences.setUnBlockStatus(this, false)
        }
        if(!TextSecurePreferences.isCopiedSeed(this)){
            showSaveYourSeedDialog()
        }
        ArchiveChatCountRepository.updateArchiveCount(
            threadDb.archivedConversationList.count
        )
    }

    override fun onPause() {
        super.onPause()
        binding.drawerLayout.closeDrawer(GravityCompat.END, false)
        val dialog = supportFragmentManager.findFragmentByTag(ConversationActionDialog.TAG)
        if (dialog is DialogFragment) {
            dialog.dismissAllowingStateLoss()
        }
        val bottomSheet = supportFragmentManager.findFragmentByTag(UserDetailsBottomSheet.TAG)
        if (bottomSheet is UserDetailsBottomSheet) {
            bottomSheet.dismissAllowingStateLoss()
        }
        swipeHelper.attachToRecyclerView(null)
        swipeHelper.attachToRecyclerView(binding.recyclerView)
    }

    private fun showSaveYourSeedDialog(){
        try {
            SaveYourSeedDialogBox(
                    showSeed = {
                        showSeed()
                    }
                ).show(supportFragmentManager, "")
        } catch (exception: Exception) {
            Timber.tag("Beldex").d("Save your seed dialog box exception $exception")
        }
    }

    private var startScanFragment = false

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == Helper.PERMISSIONS_REQUEST_CAMERA) { // If request is cancelled, the result arrays are empty.

            if (grantResults.isNotEmpty()
                && grantResults[0] == PackageManager.PERMISSION_GRANTED
            ) {
                startScanFragment = true
            } else {
                val permissionDialog = ComposeDialogContainer(
                    dialogType = DialogType.PermissionDialog,
                    onConfirm = {
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", packageName, null)
                        }.let(::startActivity)
                    },
                    onCancel = {}
                )
                permissionDialog.arguments = bundleOf(ComposeDialogContainer.EXTRA_ARGUMENT_1 to String.format(getString(R.string.permissionsCameraDenied), getString(R.string.app_name)))
                permissionDialog.show(this.supportFragmentManager, ComposeDialogContainer.TAG)
            }
        }
    }

    private val passSharedMessageToConversationScreen = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            if(result.data!=null){
                val extras = Bundle()
                val address = intent.parcelable<Address>(ConversationActivityV2.ADDRESS)
                extras.putParcelable(ConversationActivityV2.ADDRESS, address)
                extras.putLong(ConversationActivityV2.THREAD_ID, result.data!!.getLongExtra(ConversationActivityV2.THREAD_ID,-1))
                val uri = intent.parcelable<Uri>(ConversationActivityV2.URI)
                extras.putParcelable(ConversationActivityV2.URI, uri)
                extras.putString(ConversationActivityV2.TYPE,result.data!!.getStringExtra(ConversationActivityV2.TYPE))
                extras.putCharSequence(Intent.EXTRA_TEXT,result.data!!.getCharSequenceExtra(Intent.EXTRA_TEXT))
                //Shortcut launcher
                extras.putBoolean(ConversationActivityV2.SHORTCUT_LAUNCHER,true)
                val intent = Intent(this, ConversationActivityV2::class.java)
                intent.putExtras(extras)
                startActivity(intent)
            }
        }
    }

    override fun onInputFocusChanged(hasFocus : Boolean) {
        TODO("Not yet implemented")
    }

    override fun onConfirm(
        dialogType : HomeDialogType,
        threadRecord : ThreadRecord?,
        position : Int
    ) {
        when (dialogType) {
            HomeDialogType.UnblockUser -> {
                threadRecord?.let {
                    lifecycleScope.launch(Dispatchers.IO) {
                        recipientDatabase.setBlocked(it.recipient, false)
                        withContext(Dispatchers.Main) {
                            homeAdapter.notifyItemChanged(position)
                        }
                    }
                }
            }
            HomeDialogType.BlockUser -> {
                threadRecord?.let {
                    lifecycleScope.launch(Dispatchers.IO) {
                        recipientDatabase.setBlocked(it.recipient, true)
                        withContext(Dispatchers.Main) {
                            homeAdapter.notifyItemChanged(position)
                        }
                    }
                }
            }
            HomeDialogType.DeleteChat -> {
                threadRecord?.let {
                    val threadID = it.threadId
                    val recipient = it.recipient
                    lifecycleScope.launch(Dispatchers.Main) {
                        // Cancel any outstanding jobs
                        DatabaseComponent.get(this@HomeActivity).bchatJobDatabase()
                            .cancelPendingMessageSendJobs(threadID)
                        // Send a leave group message if this is an active closed group
                        if (recipient.address.isClosedGroup && DatabaseComponent.get(this@HomeActivity)
                                .groupDatabase().isActive(recipient.address.toGroupString())
                        ) {
                            var isClosedGroup: Boolean
                            var groupPublicKey: String?
                            try {
                                groupPublicKey =
                                    GroupUtil.doubleDecodeGroupID(recipient.address.toString())
                                        .toHexString()
                                isClosedGroup = DatabaseComponent.get(this@HomeActivity).beldexAPIDatabase()
                                    .isClosedGroup(groupPublicKey)
                            } catch (e: IOException) {
                                groupPublicKey = null
                                isClosedGroup = false
                            }
                            if (isClosedGroup) {
                                MessageSender.explicitLeave(groupPublicKey!!, false)
                            }
                        }
                        // Delete the conversation
                        val v2OpenGroup =
                            DatabaseComponent.get(this@HomeActivity).beldexThreadDatabase()
                                .getOpenGroupChat(threadID)
                        if (v2OpenGroup != null) {
                            OpenGroupManager.delete(
                                v2OpenGroup.server,
                                v2OpenGroup.room,
                                this@HomeActivity
                            )
                        } else {
                            lifecycleScope.launch(Dispatchers.IO) {
                                threadDb.deleteConversation(threadID)
                            }
                        }
                        // Update the badge count
                        ApplicationContext.getInstance(this@HomeActivity).messageNotifier.updateNotification(
                            this@HomeActivity
                        )
                        // Notify the user
                        val toastMessage =
                            if (recipient.isGroupRecipient) R.string.MessageRecord_left_group else R.string.activity_home_conversation_deleted_message
                        Toast.makeText(this@HomeActivity, toastMessage, Toast.LENGTH_LONG).show()
                    }
                }
            }
            HomeDialogType.IgnoreRequest -> {
                threadRecord.let {
                    lifecycleScope.launch(Dispatchers.IO) {
                        val recipient = threadRecord?.recipient
                        if (recipient!!.isContactRecipient) {
                            repository.setBlocked(recipient, true)
                            repository.deleteMessageRequest(threadRecord)
                        }
                    }
                }
            }
            else -> Unit
        }
    }

    override fun onCancel(dialogType: HomeDialogType, threadRecord: ThreadRecord?, position : Int) {
        when (dialogType) {
            HomeDialogType.DeleteChat -> {
                homeAdapter.notifyItemChanged(position)
            }
            HomeDialogType.IgnoreRequest -> {
                threadRecord.let {
                    lifecycleScope.launch(Dispatchers.IO) {
                        repository.deleteMessageRequest(threadRecord!!)
                    }
                }
            }
            else -> Unit
        }
    }

    override fun onConfirmationWithData(
        dialogType : HomeDialogType,
        data : Any?,
        threadRecord : ThreadRecord?,
        position : Int
    ) {
        when (dialogType) {
            HomeDialogType.MuteChat -> {
                val index = data as Int
                val muteUntil = when (index) {
                    0 -> System.currentTimeMillis() + TimeUnit.HOURS.toMillis(8)
                    1 -> System.currentTimeMillis() + TimeUnit.DAYS.toMillis(1)
                    2 -> System.currentTimeMillis() + TimeUnit.DAYS.toMillis(7)
                    else -> Long.MAX_VALUE
                }
                lifecycleScope.launch(Dispatchers.IO) {
                    threadRecord?.let {
                        DatabaseComponent.get(this@HomeActivity).recipientDatabase().setMuted(it.recipient, muteUntil)
                        withContext(Dispatchers.Main) {
                            homeAdapter.notifyItemChanged(position)
                        }
                    }
                }
            }
            HomeDialogType.NotificationSettings -> {
                threadRecord?.let {
                    val index = data as Int
                    lifecycleScope.launch(Dispatchers.IO) {
                        DatabaseComponent.get(this@HomeActivity)
                            .recipientDatabase()
                            .setNotifyType(it.recipient, index)

                        withContext(Dispatchers.Main) {
                            homeAdapter.notifyItemChanged(position)
                        }
                    }
                }
            }
            HomeDialogType.BlockUser -> {
                threadRecord?.let {
                    lifecycleScope.launch(Dispatchers.IO) {
                        recipientDatabase.setBlocked(it.recipient, true)
                        withContext(Dispatchers.Main) {
                            homeAdapter.notifyItemChanged(position)
                        }
                    }
                }

            }
            HomeDialogType.UnblockUser -> {
                threadRecord?.let {
                    lifecycleScope.launch(Dispatchers.IO) {
                        recipientDatabase.setBlocked(it.recipient, false)
                        withContext(Dispatchers.Main) {
                            homeAdapter.notifyItemChanged(position)
                        }
                    }
                }
            }
            else -> Unit
        }
    }
}
//endregion

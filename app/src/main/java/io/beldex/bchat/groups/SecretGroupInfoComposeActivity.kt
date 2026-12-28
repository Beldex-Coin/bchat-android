package io.beldex.bchat.groups

import io.beldex.bchat.util.BChatToast
import io.beldex.bchat.compose_utils.BChatSwitch
import android.annotation.SuppressLint
import android.app.Activity
import android.app.Activity.RESULT_OK
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import io.beldex.bchat.BaseComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import io.beldex.bchat.compose_utils.notchedCornerShape
import io.beldex.bchat.compose_utils.BChatDimens
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.border
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import com.beldex.libbchat.messaging.contacts.Contact
import com.beldex.libbchat.messaging.messages.control.ExpirationTimerUpdate
import com.beldex.libbchat.messaging.sending_receiving.MessageSender
import com.beldex.libbchat.messaging.sending_receiving.leave
import com.beldex.libbchat.mnode.MnodeAPI
import com.beldex.libbchat.utilities.Address
import com.beldex.libbchat.utilities.ExpirationUtil
import com.beldex.libbchat.utilities.GroupUtil
import com.beldex.libbchat.utilities.TextSecurePreferences.Companion.getLocalNumber
import com.beldex.libbchat.utilities.TextSecurePreferences.Companion.getProfileName
import com.beldex.libbchat.utilities.recipients.Recipient
import com.beldex.libsignal.utilities.toHexString
import dagger.hilt.android.AndroidEntryPoint
import io.beldex.bchat.ApplicationContext
import io.beldex.bchat.R
import io.beldex.bchat.compose_utils.rememberScreenShape
import io.beldex.bchat.compose_utils.BChatOutlinedTextField
import io.beldex.bchat.compose_utils.BChatTheme
import io.beldex.bchat.compose_utils.DialogContainer
import io.beldex.bchat.compose_utils.bchatBackground
import io.beldex.bchat.compose_utils.ProfilePictureComponent
import io.beldex.bchat.compose_utils.ProfilePictureMode
import io.beldex.bchat.compose_utils.appColors
import io.beldex.bchat.compose_utils.ui.ScreenContainer
import io.beldex.bchat.conversation.v2.ConversationActivityV2
import io.beldex.bchat.conversation.v2.dialogs.LeaveGroupDialog
import io.beldex.bchat.dependencies.DatabaseComponent
import io.beldex.bchat.home.NotificationSettingDialog
import io.beldex.bchat.my_account.ui.CardContainer
import io.beldex.bchat.my_account.ui.dialogs.LockOptionsDialog
import io.beldex.bchat.onboarding.ui.OnboardingTopBar
import io.beldex.bchat.util.ConfigurationMessageUtilities
import io.beldex.bchat.util.UiMode
import io.beldex.bchat.util.UiModeUtilities
import kotlinx.coroutines.launch
import java.io.IOException
import android.view.WindowManager
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import io.beldex.bchat.compose_utils.OpenSans
import io.beldex.bchat.compose_utils.RobotoMono

@AndroidEntryPoint
class SecretGroupInfoComposeActivity : BaseComponentActivity() {

    companion object {
        const val secretGroupID = "secret_group_id"
        lateinit var listenerCallback: SocialGroupInfoInterface

        fun setOnActionSelectedListener(callback: SocialGroupInfoInterface?) {
            callback?.let { listenerCallback = it }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val isDarkTheme = UiModeUtilities.getUserSelectedUiMode(this) == UiMode.NIGHT
            val view = LocalView.current
            val window = (view.context as Activity).window
            val statusBarColor = if (isDarkTheme) Color.Black else Color.White
            val navBarColor = if (isDarkTheme) Color.Black else Color.White
            SideEffect {
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    window.statusBarColor = statusBarColor.toArgb()
                    window.navigationBarColor = navBarColor.toArgb()
                }
                WindowInsetsControllerCompat(window, view).isAppearanceLightStatusBars = !isDarkTheme
                WindowInsetsControllerCompat(window, view).isAppearanceLightNavigationBars = !isDarkTheme
            }

            BChatTheme(darkTheme = isDarkTheme) {
                Surface(
                    color = Color.Transparent,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Scaffold(
                        modifier = Modifier.bchatBackground(MaterialTheme.appColors.backgroundColor),
                        // safeDrawing (bars + cutout) only: safeContent also adds the gesture-navigation
                        // edge zones, which put a wide extra gap on both sides in portrait.
                        contentWindowInsets = WindowInsets.safeDrawing,
                        containerColor = Color.Transparent
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            val context = LocalContext.current

                    val groupID = intent?.getStringExtra(secretGroupID) ?: ""
                    val viewModelFactory = SecretGroupViewModelFactory(groupID, context)
                    val secretGroupInfoViewModel = ViewModelProvider(
                        this@SecretGroupInfoComposeActivity, viewModelFactory
                    )[SecretGroupInfoViewModel::class.java]
                    val groupMembers by secretGroupInfoViewModel.groupMembers.collectAsState()

                    var tileName by remember {
                        mutableStateOf(context.getString(R.string.group_info))
                    }

                    SecretGroupInfoScreenContainer(
                        titleChange = { tileName = context.getString(R.string.group_info) },
                        context = context,
                        secretGroupInfoViewModel = secretGroupInfoViewModel,
                        title = tileName,
                        onBackClick = { finish() }
                    ) {
                        GroupDetailsScreen(
                            groupMembers = groupMembers,
                            listenerCallback = listenerCallback,
                            secretGroupInfoViewModel = secretGroupInfoViewModel,
                            showSearchView = { show ->
                                tileName = if(show) {
                                    context.getString(R.string.search_member_title)
                                } else {
                                    context.getString(R.string.group_info)
                                }
                            }
                        )
                    }
                        }
                    }
                }
            }
        }
    }

    interface SocialGroupInfoInterface {
        fun showAllMedia(recipient : Recipient)
    }
}

@SuppressLint("StateFlowValueCalledInComposition")
@Composable
fun GroupDetailsScreen(
    groupMembers : GroupMembers?,
    listenerCallback : SecretGroupInfoComposeActivity.SocialGroupInfoInterface?,
    secretGroupInfoViewModel : SecretGroupInfoViewModel,
    showSearchView : (Boolean) -> Unit
) {
    lateinit var groupID : String
    val context=LocalContext.current
    val activity=(context as? Activity)
    val lifecycleOwner=LocalLifecycleOwner.current
    val option=context.resources.getStringArray(R.array.notify_types)
    val timesOption=context.resources.getIntArray(R.array.expiration_times)
    val profileSize=36.dp
    val disAppearOption=remember {
        timesOption.map {
            ExpirationUtil.getExpirationDisplayValue(
                context,
                it
            )
        }
    }

    val allMembers=mutableListOf<String>()
    groupID=activity?.intent?.getStringExtra(SecretGroupInfoComposeActivity.secretGroupID)!!
    val groupInfo by remember {
        mutableStateOf(DatabaseComponent.get(context).groupDatabase().getGroup(groupID).get())
    }

    groupMembers?.members?.let { allMembers.addAll(it) }

    val recipient=Recipient.from(
        context, Address.fromSerialized(groupID), false
    )
    var groupName by remember {
        mutableStateOf(groupInfo.title)
    }
    var profileRefresh by remember {
        mutableStateOf(false)
    }
    val memberCount by remember(groupMembers) {
        mutableIntStateOf(groupMembers?.members?.size ?: 0)
    }
    val searchQuery by secretGroupInfoViewModel.searchQuery.collectAsState()

    var membersToDisplay by remember {
        mutableStateOf(groupMembers?.members ?: emptyList())
    }

    val resultLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            result.data?.let { data ->

                groupName = data.getStringExtra("group_name") ?: ""

                val newMemberCount =
                    data.getIntExtra("group_members_count", 0)

                if (memberCount != newMemberCount) {
                    // The list and count refresh from groupMembers once the fetch finishes.
                    secretGroupInfoViewModel.fetchGroupMembers()
                }
            }
        }
    }


    var showLeaveGroupDialog by remember {
        mutableStateOf(false)
    }

    var showNotificationSettingsDialog by remember {
        mutableStateOf(false)
    }

    var showExpireMessageDialog by remember {
        mutableStateOf(false)
    }

    var showMemberOptionDialog by remember {
        mutableStateOf(false)
    }

    var selectedItem by remember {
        mutableStateOf<String?>(null)
    }

    var showNotificationSettingsItem by remember {
        mutableStateOf(option[recipient.notifyType])
    }

    // Holds the timer in seconds (0 = off), the same value updateExpirationItem() posts.
    var showExpirationItem by remember {
        mutableIntStateOf(recipient.expireMessages)
    }

    // Observe once per screen; observing in the composable body added a new observer on every recomposition.
    DisposableEffect(lifecycleOwner) {
        val notificationObserver=Observer<String> { item -> showNotificationSettingsItem=item }
        val expirationObserver=Observer<Int> { item -> showExpirationItem=item }
        secretGroupInfoViewModel.isEnableNotification.observe(lifecycleOwner, notificationObserver)
        secretGroupInfoViewModel.isExpirationItem.observe(lifecycleOwner, expirationObserver)
        onDispose {
            secretGroupInfoViewModel.isEnableNotification.removeObserver(notificationObserver)
            secretGroupInfoViewModel.isExpirationItem.removeObserver(expirationObserver)
        }
    }


    if (showLeaveGroupDialog) {
        val admins=groupInfo.admins
        val bchatID=getLocalNumber(context)
        val isCurrentUserAdmin=admins.any { it.toString() == bchatID }
        val message=if (isCurrentUserAdmin) {
            context.resources.getString(R.string.group_delete_confirmation_message)
        } else {
            context.resources.getString(R.string.ConversationActivity_are_you_sure_you_want_to_leave_this_group)
        }
        BChatTheme(
            darkTheme=UiModeUtilities.getUserSelectedUiMode(context) == UiMode.NIGHT
        ) {
            LeaveGroupDialog(
                title=stringResource(id=R.string.ConversationActivity_leave_group),
                message=message,
                positiveButtonTitle=stringResource(id=R.string.leave),
                onLeave={
                    var groupPublicKey : String?
                    var isClosedGroup : Boolean
                    try {
                        groupPublicKey=
                            GroupUtil.doubleDecodeGroupID(recipient.address.toString())
                                .toHexString()
                        isClosedGroup=DatabaseComponent.get(context).beldexAPIDatabase()
                            .isClosedGroup(groupPublicKey)
                    } catch (e : IOException) {
                        groupPublicKey=null
                        isClosedGroup=false
                    }
                    try {
                        if (isClosedGroup) {
                            val appContext = context.applicationContext
                            // Publish a fresh config right away so a restored account already knows this group was left.
                            MessageSender.leave(groupPublicKey!!, true).success {
                                ConfigurationMessageUtilities.forceSyncConfigurationNowIfNeeded(appContext)
                            }
                            activity.finish()
                        } else {
                            BChatToast.error(
                                context,
                                R.string.ConversationActivity_error_leaving_group,
                                Toast.LENGTH_LONG
                            ).show()
                            showLeaveGroupDialog=false
                        }
                    } catch (e : Exception) {
                        BChatToast.error(
                            context,
                            R.string.ConversationActivity_error_leaving_group,
                            Toast.LENGTH_LONG
                        ).show()
                        showLeaveGroupDialog=false
                    }
                },
                onCancel={
                    showLeaveGroupDialog=false
                }
            )
        }
    }

    if (showNotificationSettingsDialog) {
        BChatTheme(
            darkTheme=UiModeUtilities.getUserSelectedUiMode(context) == UiMode.NIGHT
        ) {
            NotificationSettingDialog(
                onDismiss={
                    showNotificationSettingsDialog=false
                },
                onClick={
                    showNotificationSettingsDialog=false
                },
                options=option.toList(),
                currentValue=option[recipient.notifyType],
                onValueChanged={ _, index ->
                    DatabaseComponent.get(context).recipientDatabase()
                        .setNotifyType(recipient, index.toString().toInt())
                    secretGroupInfoViewModel.updateNotificationType(option[index])
                    showNotificationSettingsDialog=false
                }
            )
        }
    }

    if (showExpireMessageDialog) {
        // The timer can hold a value that isn't in this app's list (set from another device): fall back to Off.
        val currentExpirationIndex=timesOption.indexOf(recipient.expireMessages).coerceAtLeast(0)
        BChatTheme(
            darkTheme=UiModeUtilities.getUserSelectedUiMode(context) == UiMode.NIGHT
        ) {
            LockOptionsDialog(
                title=stringResource(R.string.disappearing_messages),
                options=disAppearOption,
                currentValue=disAppearOption[currentExpirationIndex],
                onDismiss={
                    showExpireMessageDialog=false
                },
                onValueChanged={ _, index ->
                    showExpireMessageDialog=false
                    if (recipient.expireMessages != timesOption[index]) {
                        val expirationTime=timesOption[index]
                        val message=ExpirationTimerUpdate(expirationTime)
                        message.recipient=recipient.address.serialize()
                        message.sentTimestamp=MnodeAPI.nowWithOffset
                        val expiringMessageManager=
                            ApplicationContext.getInstance(context).expiringMessageManager
                        expiringMessageManager.setExpirationTimer(message)
                        MessageSender.send(message, recipient.address)
                        secretGroupInfoViewModel.updateExpirationItem(expirationTime)
                    }
                }
            )
        }
    }

    if(showMemberOptionDialog){
        BChatTheme(
            darkTheme=UiModeUtilities.getUserSelectedUiMode(context) == UiMode.NIGHT
        ) {
            MemberDetailsDialog(
                onDismiss={
                    showMemberOptionDialog=false
                },
                context = context,
                member = selectedItem ?: ""
            )
        }
    }

    fun getUserDisplayName(publicKey : String) : String {
        return if(publicKey == getLocalNumber(context)) {
            getProfileName(context) ?: publicKey
        } else {
            val contact=DatabaseComponent.get(context).bchatContactDatabase()
                .getContactWithBchatID(publicKey)
            contact?.displayName(Contact.ContactContext.REGULAR, context) ?: publicKey
        }
    }

    fun editSecretGroup(context : Context, thread : Recipient) {
        if (!thread.isClosedGroupRecipient) {
            return
        }
        val intent=Intent(context, EditClosedGroupActivity::class.java)
        intent.putExtra(EditClosedGroupActivity.groupIDKey, groupID)
        resultLauncher.launch(intent)
    }

    val groupAdmin by remember {
        mutableStateOf(groupInfo.admins.toString().trim('[', ']'))
    }

    fun isSecretGroupIsActive():Boolean {
        return if (recipient.isClosedGroupRecipient) {
            val isActive = (groupInfo?.isActive == true)
            isActive
        } else {
            true
        }
    }

    LaunchedEffect(searchQuery, groupMembers) {
        membersToDisplay = if (searchQuery.isNotEmpty()) {
            groupMembers?.members?.filter { member ->
                val displayName = getUserDisplayName(member)
                displayName.contains(searchQuery, ignoreCase = true)
            } ?: emptyList()
        } else {
            groupMembers?.members ?: emptyList()
        }
    }


    fun String.capitalizeFirstLetter() : String {
        return this.replaceFirstChar { it.uppercase() }
    }

    var isShowSearchBottomSheet by remember {
        mutableStateOf(false)
    }
    DisposableEffect(lifecycleOwner) {
        val bottomSheetObserver=Observer<Boolean> { isVisible -> isShowSearchBottomSheet=isVisible }
        secretGroupInfoViewModel.isShowBottomSheet.observe(lifecycleOwner, bottomSheetObserver)
        onDispose {
            secretGroupInfoViewModel.isShowBottomSheet.removeObserver(bottomSheetObserver)
        }
    }

    if (isShowSearchBottomSheet) {
        // Figma "search_member": a full screen with a back arrow, a bordered search box and plain rows.
        Dialog(
            onDismissRequest = {
                showSearchView(false)
                secretGroupInfoViewModel.updateVisibleBottomSheet(false)
            },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnClickOutside = false,
                decorFitsSystemWindows = false
            )
        ) {
            val focusRequester=remember { FocusRequester() }
            val coroutineScope=rememberCoroutineScope()

            LaunchedEffect(Unit) {
                coroutineScope.launch {
                    focusRequester.requestFocus()
                }
            }

            val dialogView = LocalView.current
            val isDarkPalette = MaterialTheme.appColors.backgroundColor.luminance() < 0.5f
            DisposableEffect(dialogView) {
                val window = (dialogView as? DialogWindowProvider)?.window
                val previous = window?.attributes?.softInputMode
                window?.setSoftInputMode(
                    WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                )
                if (window != null) {
                    window.statusBarColor = android.graphics.Color.TRANSPARENT
                    window.navigationBarColor = android.graphics.Color.TRANSPARENT
                    WindowCompat.getInsetsController(window, dialogView).apply {
                        isAppearanceLightStatusBars = !isDarkPalette
                        isAppearanceLightNavigationBars = !isDarkPalette
                    }
                }
                onDispose {
                    if (previous != null) window?.setSoftInputMode(previous)
                }
            }

            ScreenContainer(
                title = stringResource(id = R.string.search_member_title),
                onBackClick = {
                    showSearchView(false)
                    secretGroupInfoViewModel.updateVisibleBottomSheet(false)
                },
                modifier = Modifier
                    .fillMaxSize()
                    .bchatBackground(MaterialTheme.appColors.backgroundColor)
                    // Edge-to-edge: the background runs under the status / navigation bars while the
                    // toolbar and content are inset below them.
                    .windowInsetsPadding(WindowInsets.systemBars)
                    .imePadding()
            ) {
                Column(modifier=Modifier.padding(16.dp)) {

                    BChatOutlinedTextField(
                        value=searchQuery,
                        onValueChange={
                            secretGroupInfoViewModel.updateSearchQuery(it)
                        },
                        placeHolder=stringResource(id=R.string.search_contact).uppercase(),
                        placeHolderColor=MaterialTheme.appColors.disabledButtonText,
                        textColor=MaterialTheme.appColors.callContentColor,
                        unFocusedContainerColor=MaterialTheme.appColors.searchFieldBackground,
                        focusedContainerColor=MaterialTheme.appColors.searchFieldBackground,
                        focusedBorderColor=MaterialTheme.appColors.optionBorder,
                        unFocusedBorderColor=MaterialTheme.appColors.optionBorder,
                        selectionColors=MaterialTheme.appColors.textSelectionColor,
                        cursorColor=MaterialTheme.appColors.textSelectionColor,
                        shape=RectangleShape,
                        leadingIcon={
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription="clear search text",
                                tint = MaterialTheme.appColors.disabledButtonText,
                            )
                        },
                        trailingIcon={
                            if (searchQuery.isNotEmpty()) {
                                Icon(
                                    imageVector=Icons.Default.Clear,
                                    contentDescription="clear search text",
                                    tint=MaterialTheme.appColors.secondaryContentColor,
                                    modifier=Modifier.clickable {
                                        secretGroupInfoViewModel._searchQuery.value=""
                                    }
                                )
                            }
                        },
                        modifier=Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)

                    )

                    LazyColumn(modifier=Modifier.padding(top=16.dp)) {

                        items(
                            items = membersToDisplay,
                            key = { member -> member }
                        ) { member ->

                            Row(
                                modifier=Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                                    .clickable {
                                        if (getLocalNumber(context) != member) {
                                            selectedItem = member
                                            showMemberOptionDialog = true
                                        }
                                    },
                                verticalAlignment=Alignment.CenterVertically
                            )
                            {
                                Box(
                                    modifier=Modifier
                                        .padding(1.dp)
                                        .height(40.dp)
                                        .width(40.dp),
                                    contentAlignment=Alignment.Center,
                                ) {
                                    ProfilePictureComponent(
                                        publicKey = member,
                                        displayName = getUserDisplayName(member),
                                        containerSize = 40.dp,
                                        pictureMode = ProfilePictureMode.SmallPicture
                                    )
                                }
                                Spacer(modifier=Modifier.width(16.dp))
                                Column(modifier=Modifier.weight(1f)) {
                                    Text(
                                        text=getUserDisplayName(member).capitalizeFirstLetter(),
                                        style=MaterialTheme.typography.bodyMedium.copy(
                                            fontSize=16.sp,
                                            color=MaterialTheme.appColors.textColor
                                        ),
                                        modifier=Modifier.padding(end=8.dp)
                                    )
                                }
                                Spacer(modifier=Modifier.width(16.dp))
                                if (groupAdmin.contains(member)) {
                                    Image(
                                        painter=painterResource(id=R.drawable.ic_group_admin),
                                        contentDescription="admin crown",
                                        modifier=Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier=Modifier.width(8.dp))
                            }
                        }
                        item {
                            if (membersToDisplay.isEmpty()) {
                                Text(
                                    text= stringResource(R.string.no_records_found),
                                    style=MaterialTheme.typography.bodyMedium.copy(
                                        fontSize=14.sp,
                                        color=MaterialTheme.appColors.textColor
                                    ),
                                    modifier=Modifier.padding(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }


    val isLandscape = rememberScreenShape().isLandscape
    val groupHeader: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier=Modifier
                    .padding(4.dp)
                    .size(90.dp)
                    .align(Alignment.CenterHorizontally),
                contentAlignment=Alignment.Center
            ) {
                val pictureType=ProfilePictureMode.GroupPicture
                val members=DatabaseComponent.get(context).groupDatabase()
                    .getGroupMemberAddresses(recipient.address.toGroupString(), true)
                    .sorted()
                    .take(2).toMutableList()
                val additionalPk=members.getOrNull(1)?.serialize() ?: ""
                val additionalDisplay=getUserDisplayName(additionalPk)
                ProfilePictureComponent(
                    publicKey = recipient.address.toString(),
                    displayName = recipient.name.toString(),
                    additionalPublicKey = additionalPk,
                    additionalDisplayName = additionalDisplay,
                    containerSize = 70.dp,
                    pictureMode = pictureType,
                    isGroupInfo = true
                )
            }

            Row(
                modifier=Modifier.fillMaxWidth(),
                verticalAlignment=Alignment.CenterVertically,
                horizontalArrangement=Arrangement.Center
            ) {
                Column(
                    horizontalAlignment=Alignment.CenterHorizontally
                ) {
                    Text(
                        text=groupName.capitalizeFirstLetter(),
                        style=MaterialTheme.typography.titleMedium.copy(
                            fontSize=18.sp,
                            fontWeight=FontWeight(800),
                            color=MaterialTheme.appColors.textColor
                        )
                    )
                }
            }
            Spacer(modifier=Modifier.height(8.dp))
        }
    }

    Column() {

        if (!isLandscape) groupHeader()

        Column(modifier=Modifier.padding(12.dp)) {

            LazyColumn()
            {
                if (isLandscape) item { groupHeader() }
                item() {
                    Column(
                        modifier = Modifier
                            .border(1.dp, MaterialTheme.appColors.pinBoxInactiveBorder)
                            .padding(
                                start = 8.dp,
                                top = 16.dp,
                                end = 8.dp,
                                bottom = 8.dp
                            )
                    ) {
                        NavigationItem(
                            stringResource(R.string.all_media),
                            painterResource(id = R.drawable.ic_all_media),
                            onItemClick = { listenerCallback?.showAllMedia(recipient) },
                            checked = false,
                            showSwitch = false,
                            null
                        )
                        NavigationItem(
                            stringResource(R.string.disappearing_messages),
                            painterResource(id = R.drawable.ic_disappearing_message),
                            onItemClick = {
                                if (isSecretGroupIsActive()) {
                                    showExpireMessageDialog = true
                                } else {
                                    BChatToast.error(
                                        context,
                                        context.getString(R.string.no_participate_content),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            checked = showExpirationItem != 0,
                            showSwitch = true,
                            subTitle = context.getString(R.string.disappearing_info),
                            iconSize = 20.dp
                        )
                        NavigationItem(
                            stringResource(R.string.activity_edit_closed_group_title),
                            painterResource(id = R.drawable.ic_group_edit),
                            onItemClick = {
                                if (isSecretGroupIsActive()) {
                                    editSecretGroup(context, recipient)
                                } else {
                                    BChatToast.error(
                                        context,
                                        context.getString(R.string.no_participate_content),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            checked = false,
                            false,
                            null,
                            iconSize = 20.dp
                        )
                        NavigationItem(
                            stringResource(R.string.notify_for_mentions_only),
                            painterResource(id = R.drawable.ic_mention_only),
                            onItemClick = {
                                if (isSecretGroupIsActive()) {
                                    showNotificationSettingsDialog = true
                                } else {
                                    BChatToast.error(
                                        context,
                                        context.getString(R.string.no_participate_content),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }

                            },
                            checked = showNotificationSettingsItem == context.getString(R.string.notify_type_mentions),
                            showSwitch = true,
                            subTitle = context.getString(R.string.notification_info),
                            iconSize = 20.dp
                        )
                    }
                }

                item {
                    Divider(
                        color = MaterialTheme.appColors.dividerColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(0.5f)
                    )
                }

                item {
                    Spacer(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(24.dp)
                    )
                }

                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                MaterialTheme.appColors.pinBoxInactiveBorder
                            )
                            .padding(12.dp)
                    ) {

                        // Member count and search
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    color = MaterialTheme.appColors.onboardingPrimaryButtonDisabledBackground,
                                    shape = RectangleShape
                                ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.ConversationActivity_member_count,
                                    memberCount
                                ),
                                color = MaterialTheme.appColors.emptyStateContent,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight(400)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 18.dp, vertical = 12.dp)
                            )

                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "search members",
                                tint = MaterialTheme.appColors.emptyStateContent,
                                modifier = Modifier
                                    .padding(end = 16.dp)
                                    .size(20.dp)
                                    .clickable {
                                        showSearchView(true)
                                        secretGroupInfoViewModel.updateVisibleBottomSheet(true)
                                    }
                            )
                        }

                        // Group members list
                        groupMembers?.members?.forEach { member ->

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp)
                                    .clickable {
                                        if (getLocalNumber(context) != member) {
                                            selectedItem = member
                                            showMemberOptionDialog = true
                                        }
                                    },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(1.dp)
                                        .size(40.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    ProfilePictureComponent(
                                        publicKey = member,
                                        displayName = getUserDisplayName(member),
                                        containerSize = 40.dp,
                                        pictureMode = ProfilePictureMode.SmallPicture
                                    )
                                }

                                Spacer(modifier = Modifier.width(16.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = getUserDisplayName(member).capitalizeFirstLetter(),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontSize = 16.sp,
                                            color = MaterialTheme.appColors.textColor
                                        ),
                                        modifier = Modifier.padding(end = 8.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(16.dp))

                                if (groupAdmin.contains(member)) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_group_admin),
                                        contentDescription = "admin crown",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))
                            }
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(notchedCornerShape(BChatDimens.NotchMedium))
                            .background(
                                MaterialTheme.appColors.negativeRedButtonBorder.copy(alpha = 0.1f),
                                notchedCornerShape(BChatDimens.NotchMedium)
                            )
                            .border(
                                0.5.dp,
                                MaterialTheme.appColors.negativeRedButtonBorder,
                                notchedCornerShape(BChatDimens.NotchMedium)
                            )
                            .clickable {
                                if (isSecretGroupIsActive()) {
                                    showLeaveGroupDialog = true
                                } else {
                                    BChatToast.error(
                                        context,
                                        context.getString(R.string.no_participate_content),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                            .padding(horizontal = 20.dp, vertical = 20.dp)
                    ) {
                        Icon(
                            painterResource(id = R.drawable.ic_leave_group),
                            contentDescription = "exit group",
                            tint = MaterialTheme.appColors.negativeRedButtonBorder,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = stringResource(R.string.leave_group),
                            color = MaterialTheme.appColors.negativeRedButtonBorder,
                            fontFamily = OpenSans,
                            fontSize = 16.sp
                        )
                    }
                }


                }
            }
    }
}

@Composable
fun NavigationItem(
    label : String,
    icon : Painter,
    onItemClick : () -> Unit,
    checked : Boolean,
    showSwitch : Boolean,
    subTitle : String?,
    iconSize: Dp = 22.dp
) {

    val iconTint = MaterialTheme.appColors.editTextColor
    val iconColorFilter = if (iconTint.luminance() > 0.5f) ColorFilter.tint(iconTint) else null

    Column(modifier=Modifier) {

        Row(
            modifier=Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .clickable {
                    onItemClick()
                },
            verticalAlignment=Alignment.CenterVertically,

            ) {
            Image(
                painter=icon,
                contentDescription=label,
                colorFilter=iconColorFilter,
                modifier=Modifier.size(iconSize)
            )
            Spacer(modifier=Modifier.width(16.dp))

            Column(
                modifier=Modifier.weight(1f)
            ) {
                Text(
                    text=label,
                    style=MaterialTheme.typography.titleMedium.copy(
                        fontSize=14.sp,
                        fontWeight=FontWeight(400),
                        color=MaterialTheme.appColors.textColor
                    )
                )
                if (subTitle != null) {
                    Text(
                        text=subTitle,
                        style=MaterialTheme.typography.labelSmall.copy(
                            color=Color(0xACACACAC),
                            fontWeight=FontWeight(600),
                            fontSize=12.sp
                        ),
                        modifier=Modifier
                            .padding(top=8.dp, end=16.dp)
                    )
                }
            }
            Spacer(modifier=Modifier.width(8.dp))

            if (!showSwitch) {
                Icon(
                    imageVector=Icons.Default.ArrowForwardIos,
                    contentDescription=label,
                    tint=MaterialTheme.appColors.callContentColor.copy(alpha = 0.5f),
                    modifier=Modifier.size(16.dp)
                )
            } else {
                BChatSwitch(
                    checked=checked,
                    onCheckedChange={ onItemClick() }
                )
            }
        }
    }
}

@Composable
private fun SecretGroupInfoScreenContainer(
    titleChange : () ->  Unit,
    context : Context,
    secretGroupInfoViewModel : SecretGroupInfoViewModel,
    title : String,
    wrapInCard : Boolean=true,
    onBackClick : () -> Unit,
    actionItems : @Composable () -> Unit={},
    content : @Composable () -> Unit,
) {

    BackHandler {
        if (title == context.getString(R.string.search_member_title)) {
            secretGroupInfoViewModel.updateVisibleBottomSheet(false)
            titleChange()
            secretGroupInfoViewModel._searchQuery.value = ""
        } else {
            onBackClick()
            secretGroupInfoViewModel._searchQuery.value = ""
        }
    }

    Column(
        modifier=Modifier
            .fillMaxSize()

    ) {
        OnboardingTopBar(
            title = title,
            onBackClick = onBackClick,
            actions = { actionItems() }
        )

        Spacer(modifier=Modifier.height(12.dp))

        if (wrapInCard) {
            CardContainer(
                modifier=Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                content()
            }
        } else {
            content()
        }
    }
}

@Composable
fun MemberDetailsDialog(
    onDismiss : () -> Unit,
    context : Context,
    member : String
) {
    val activity=(context as? Activity)

    val options=context.resources.getStringArray(R.array.members_options)

    fun truncatedPublicKey(text : String) : String {
        if (text.length <= 8) {
            return text
        }
        return "${text.substring(0, 4)}...${text.substring(text.length - 4, text.length)}"
    }

    fun copyPublicKey(bchatID : String) {
        val clipboard=context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip=ClipData.newPlainText("Chat ID", bchatID)
        clipboard.setPrimaryClip(clip)
        BChatToast.makeText(context, R.string.copied_to_clipboard, Toast.LENGTH_SHORT).show()
    }

    fun getUserDisplayName(publicKey : String) : String {
        return if (publicKey == getLocalNumber(context)) {
            getProfileName(context) ?: truncatedPublicKey(publicKey)
        } else {
            val contact=DatabaseComponent.get(context).bchatContactDatabase()
                .getContactWithBchatID(publicKey)
            contact?.displayName(Contact.ContactContext.REGULAR, context) ?: truncatedPublicKey(publicKey)
        }
    }

    DialogContainer(
        dismissOnBackPress=false,
        dismissOnClickOutside=false,
        onDismissRequest=onDismiss,
    ) {
        Box(
            modifier=Modifier.fillMaxWidth()
        ) {

            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 25.dp, bottom = 25.dp),
                Arrangement.Center,
                Alignment.CenterHorizontally
            ) {

                Row(modifier=Modifier.padding(bottom=8.dp)) {
                    LazyColumn(
                        verticalArrangement=Arrangement.spacedBy(8.dp),
                        modifier=Modifier
                            .weight(1f)

                    ) {
                        itemsIndexed(options) { index, item ->
                            Column(
                                modifier=Modifier
                                    .fillMaxSize()
                                    .padding(vertical = 4.dp),
                                verticalArrangement=Arrangement.Center,
                                horizontalAlignment=Alignment.Start,
                            ) {
                                Text(
                                    text=if (index == 0) {
                                        item + " " + getUserDisplayName(member)
                                    } else item,
                                    style=MaterialTheme.typography.titleMedium.copy(
                                        color=MaterialTheme.appColors.editTextColor,
                                        fontFamily = RobotoMono,
                                        fontSize=14.sp,
                                        fontWeight=FontWeight(400)
                                    ),
                                    modifier=Modifier
                                        .padding(10.dp)
                                        .clickable {
                                            when (index) {
                                                0 -> {
                                                    val recipient = Recipient.from(
                                                        context,
                                                        Address.fromSerialized(member),
                                                        false
                                                    )
                                                    val existingThread = DatabaseComponent
                                                        .get(context)
                                                        .threadDatabase()
                                                        .getThreadIdIfExistsFor(recipient)
                                                    if (activity != null) {
                                                        createConversation(
                                                            threadId = existingThread,
                                                            address = recipient.address,
                                                            activity = activity,
                                                            context = context
                                                        )
                                                    }
                                                    onDismiss()
                                                }

                                                1 -> {
                                                    copyPublicKey(member)
                                                    onDismiss()
                                                }
                                            }
                                        }
                                )
                            }
                        }
                    }
                    Icon(
                        painter=painterResource(id=R.drawable.ic_close),
                        contentDescription="",
                        tint=MaterialTheme.appColors.editTextColor,
                        modifier=Modifier
                            .padding(end = 8.dp, bottom = 16.dp)
                            .clickable {
                                onDismiss()
                            }
                    )
                }

            }
        }
    }
}

private fun getBaseShareIntent(target : Class<*>, context : Context) : Intent {
    val intent=Intent(context, target)
    val bundle=Bundle()
    bundle.putParcelable(ConversationActivityV2.URI, intent.data)
    bundle.putString(ConversationActivityV2.TYPE, intent.type)
    return intent
}

private fun createConversation(
    threadId : Long,
    address : Address,
    activity : Activity,
    context : Context
) {
    val intent : Intent=getBaseShareIntent(ConversationActivityV2::class.java, context)
    intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK)
    intent.putExtra(ConversationActivityV2.ADDRESS, address)
    intent.putExtra(ConversationActivityV2.THREAD_ID, threadId)
    activity.startActivity(intent)
}

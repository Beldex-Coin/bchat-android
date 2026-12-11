package io.beldex.bchat.home

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.text.SpannableStringBuilder
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowInsetsControllerCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.beldex.libbchat.utilities.Address
import com.beldex.libbchat.utilities.recipients.Recipient
import dagger.hilt.android.AndroidEntryPoint
import io.beldex.bchat.BaseComponentActivity
import io.beldex.bchat.R
import io.beldex.bchat.compose_utils.BChatTheme
import io.beldex.bchat.compose_utils.ProfilePictureComponent
import io.beldex.bchat.compose_utils.ProfilePictureMode
import io.beldex.bchat.compose_utils.appColors
import io.beldex.bchat.compose_utils.bchatBackground
import io.beldex.bchat.compose_utils.darkColors
import io.beldex.bchat.compose_utils.lightColors
import io.beldex.bchat.compose_utils.ui.ScreenContainer
import io.beldex.bchat.conversation_v2.getUserDisplayName
import io.beldex.bchat.dependencies.DatabaseComponent
import io.beldex.bchat.home.search.GlobalSearchViewModel
import io.beldex.bchat.home.search.getSearchName
import io.beldex.bchat.search.SearchActivityResults
import io.beldex.bchat.search.SearchResults
import io.beldex.bchat.textformatter.TextFormatter
import io.beldex.bchat.textformatter.TextFormatter.toAnnotatedString
import io.beldex.bchat.util.DateUtils
import io.beldex.bchat.util.UiMode
import io.beldex.bchat.util.UiModeUtilities
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.colorResource
import io.beldex.bchat.compose_utils.RobotoMono
import io.beldex.bchat.compose_utils.NotchCorner
import io.beldex.bchat.compose_utils.singleCornerCutShape

@AndroidEntryPoint
class SearchActivity : BaseComponentActivity() {

    companion object {
        const val EXTRA_SEARCH_DATA = "io.beldex.bchat.EXTRA_SEARCH_DATA"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val isDarkTheme = UiModeUtilities.getUserSelectedUiMode(this) == UiMode.NIGHT
            val focusManager = LocalFocusManager.current
            val view = LocalView.current
            val window = (view.context as Activity).window
            val statusBarColor = if (isDarkTheme) darkColors.backgroundColor else lightColors.backgroundColor
            val navBarColor = if (isDarkTheme) darkColors.backgroundColor else lightColors.backgroundColor
            SideEffect {
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    window.statusBarColor = statusBarColor.toArgb()
                    window.navigationBarColor = navBarColor.toArgb()
                }
                WindowInsetsControllerCompat(window, view).isAppearanceLightStatusBars = !isDarkTheme
                WindowInsetsControllerCompat(window, view).isAppearanceLightNavigationBars = !isDarkTheme
            }
            BChatTheme(
                darkTheme = isDarkTheme
            ) {
                Surface {
                    Scaffold {
                        ScreenContainer(
                            title = stringResource(id = R.string.SearchToolbar_search),
                            onBackClick = {
                                focusManager.clearFocus()
                                finish() },
                            modifier = Modifier
                                .fillMaxSize()
                                .bchatBackground(MaterialTheme.appColors.backgroundColor)
                                .padding(it)
                        ) {
                            val viewModel: GlobalSearchViewModel = hiltViewModel()
                            val query by viewModel.queryText.collectAsState()
                            val results by viewModel.searchResults.collectAsState()
                            SearchView(
                                searchQuery = query.toString(),
                                results = results,
                                onQueryChanged = viewModel::postQuery,
                                onClick = { result ->
                                    setResult(result = result)
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),
                                isDarkTheme
                            )
                        }
                    }
                }
            }
        }
    }

    private fun setResult(result: SearchResults) {
        val data = Intent()
        var searchData: SearchActivityResults? = null
        when (result) {
            is SearchResults.Contact -> {
                searchData = SearchActivityResults.Contact(Address.fromSerialized(result.contact.bchatID))
            }
            is SearchResults.GroupConversation -> {
                searchData = SearchActivityResults.GroupConversation(result.groupRecord.encodedId)
            }
            is SearchResults.Header -> {

            }
            is SearchResults.Message -> {
                searchData = SearchActivityResults.Message(
                    threadId = result.messageResult.threadId,
                    timeStamp = result.messageResult.sentTimestampMs,
                    author = result.messageResult.messageRecipient.address
                )
            }
            is SearchResults.SavedMessages -> {
                searchData = SearchActivityResults.SavedMessage(Address.fromSerialized(result.currentUserPublicKey))
            }
        }
        data.putExtra(EXTRA_SEARCH_DATA, searchData)
        setResult(Activity.RESULT_OK, data)
        finish()
    }
}

@Composable
private fun SearchView(
    searchQuery: String,
    results: List<SearchResults>,
    onQueryChanged: (String) -> Unit,
    onClick: (SearchResults) -> Unit,
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean
) {
    val lifeCycle = LocalLifecycleOwner.current
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    val onSearchResultClick: (SearchResults) -> Unit = { result ->
        focusManager.clearFocus()
        onClick(result)
    }
    LaunchedEffect(key1 = Unit) {
        lifeCycle.lifecycleScope.launch {
            lifeCycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                delay(200)
                focusRequester.requestFocus()
            }
        }
    }
    Column(
        modifier = modifier
    ) {
        Card(
            shape = RectangleShape,
            border = BorderStroke(1.dp, MaterialTheme.appColors.callDeviceCardBorder),
            modifier = Modifier
                .fillMaxWidth()
        ) {
            TextField(
                value = searchQuery,
                onValueChange = onQueryChanged,
                placeholder = {
                    var placeholderFontSize by remember { mutableStateOf(14.sp) }
                    Text(
                        text = stringResource(id = R.string.search_people_and_groups).uppercase(),
                        modifier = Modifier.padding(start = 4.dp),
                        maxLines = 1,
                        softWrap = false,
                        fontFamily = RobotoMono,
                        fontWeight = FontWeight.Light,
                        fontSize = placeholderFontSize,
                        color = colorResource(R.color.chat_input_hint),
                        onTextLayout = { result ->
                            if (result.didOverflowWidth && placeholderFontSize.value > 9f) {
                                placeholderFontSize = (placeholderFontSize.value * 0.92f).sp
                            }
                        }
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions.Default.copy(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Done
                ),
                colors = TextFieldDefaults.colors(
                    disabledTextColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent,
                    focusedContainerColor = MaterialTheme.appColors.selectedItemBackground,
                    unfocusedContainerColor = MaterialTheme.appColors.selectedItemBackground,
                    cursorColor = MaterialTheme.appColors.primaryButtonColor,
                    selectionColors = TextSelectionColors(
                        handleColor = MaterialTheme.appColors.primaryButtonColor,
                        backgroundColor = MaterialTheme.appColors.primaryButtonColor
                    )
                ),
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_home_search),
                        contentDescription = stringResource(R.string.SearchToolbar_search),
                        tint = colorResource(R.color.chat_input_hint),
                        modifier = Modifier.size(14.dp)
                    )
                },
                trailingIcon = {
                    if(searchQuery.isNotEmpty()) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = stringResource(R.string.clear),
                            tint = MaterialTheme.appColors.onboardingBodyColor,
                            modifier = Modifier.clickable(
                                onClick = {
                                    onQueryChanged("")
                                }
                            )
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            items(
                // "Contacts and Groups" header first, then Note to Self, then the rest in order.
                items = results.sortedBy {
                    when {
                        it is SearchResults.Header && it.title == R.string.global_search_contacts_groups -> 0
                        it is SearchResults.SavedMessages -> 1
                        else -> 2
                    }
                },
                key = {
                    when (it) {
                        is SearchResults.Contact -> {
                            it.contact.bchatID
                        }
                        is SearchResults.GroupConversation -> {
                            it.groupRecord.encodedId
                        }
                        is SearchResults.Header -> {
                            it.title
                        }
                        is SearchResults.Message -> {
                            it.messageResult.sentTimestampMs
                        }
                        is SearchResults.SavedMessages -> {
                            it.currentUserPublicKey
                        }
                    }
                }
            ) {
                when (it) {
                    is SearchResults.Contact -> {
                        ContactView(
                            model = it,
                            onClick = onSearchResultClick
                        )
                    }
                    is SearchResults.GroupConversation -> {
                        GroupConversationView(
                            model = it,
                            onClick = onSearchResultClick
                        )
                    }
                    is SearchResults.Header -> {
                        Text(
                            text = stringResource(id = it.title),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = MaterialTheme.appColors.homeBannerText
                            )
                        )
                    }
                    is SearchResults.Message -> {
                        MessageView(
                            model = it,
                            query = searchQuery,
                            onClick = onSearchResultClick
                        )
                    }
                    is SearchResults.SavedMessages -> {
                        // Figma "note_to_self": square row with a hairline and an icon tile cut at the top right only.
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.appColors.dialogPanelGradientStart)
                                .border(1.dp, MaterialTheme.appColors.callDeviceCardBorder)
                                .clickable { onSearchResultClick(it) }
                                .padding(horizontal = 14.dp, vertical = 14.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(42.dp)
                                    .background(
                                        MaterialTheme.appColors.messageRequestItemBackground,
                                        singleCornerCutShape(9.dp, NotchCorner.TopRight)
                                    )
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_note_to_self_row),
                                    contentDescription = null,
                                    tint = MaterialTheme.appColors.editTextColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(
                                text = stringResource(id = R.string.note_to_self),
                                color = MaterialTheme.appColors.editTextColor,
                                fontFamily = RobotoMono,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactView(
    model: SearchResults.Contact,
    onClick: (SearchResults) -> Unit
) {
    val context = LocalContext.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                onClick(model)
            }
    ) {
        val recipient = Recipient.from(context, Address.fromSerialized(model.contact.bchatID), false)

        ProfilePictureComponent(
            publicKey = recipient.address.toString(),
            displayName = getUserDisplayName(recipient.address.toString(), context),
            containerSize = ProfilePictureMode.SmallPicture.size,
            pictureMode = ProfilePictureMode.SmallPicture
        )

        Spacer(modifier = Modifier.width(16.dp))

        Text(
            text = model.contact.getSearchName(),
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MessageView(
    model: SearchResults.Message,
    query: String,
    onClick: (SearchResults) -> Unit
) {
    val context = LocalContext.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                onClick(model)
            }
    ) {
        val recipient = model.messageResult.conversationRecipient
        val messageDate = DateUtils.getDisplayFormattedTimeSpanString(context, Locale.getDefault(), model.messageResult.sentTimestampMs)
        val textSpannable = SpannableStringBuilder()
        if (model.messageResult.conversationRecipient != model.messageResult.messageRecipient) {
            // group chat, bind
            val text = "${model.messageResult.messageRecipient.getSearchName()}: "
            textSpannable.append(text)
        }
        textSpannable.append(
            model.messageResult.bodySnippet
        )

        val annotatedText = remember(model.messageResult.bodySnippet, model.messageResult.messageRecipient) {
            TextFormatter.formatForSentMessage(context, textSpannable).toAnnotatedString()
        }
        val highlightTextColor = MaterialTheme.appColors.dialogPositiveButtonText
        val highlightBackground = MaterialTheme.appColors.searchHighlightBackground
        val highlightRanges = remember(annotatedText, query) {
            findHighlightRanges(annotatedText.text, query)
        }
        val highlightedText = remember(annotatedText, highlightRanges, highlightTextColor) {
            AnnotatedString.Builder(annotatedText).apply {
                highlightRanges.forEach { range ->
                    addStyle(SpanStyle(color = highlightTextColor), range.first, range.last + 1)
                }
            }.toAnnotatedString()
        }
        var snippetLayout by remember { mutableStateOf<TextLayoutResult?>(null) }

        val address = recipient.address
        if (recipient.isGroupRecipient) {
            val groupRecipients = remember {
                DatabaseComponent.get(context).groupDatabase()
                    .getGroupMemberAddresses(recipient.address.toGroupString(), true)
                    .sorted()
                    .take(2)
                    .toMutableList()
            }
            GetGroupProfilePicture(
                context = context,
                isOpenGroup = recipient.isOpenGroupRecipient,
                address = address,
                groupRecipients = groupRecipients,
                title = recipient.name,
                recipient = recipient.address.toString()
            )
        } else {
            ProfilePictureComponent(
                publicKey = address.toString(),
                displayName = getUserDisplayName(address.toString(), context),
                containerSize = ProfilePictureMode.SmallPicture.size,
                pictureMode = ProfilePictureMode.SmallPicture
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(
            modifier = Modifier
                .weight(1f)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
            ) {
                Text(
                    text = model.messageResult.conversationRecipient.toShortString(),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = messageDate,
                    fontFamily = RobotoMono,
                    fontSize = 10.sp,
                    color = MaterialTheme.appColors.onboardingCaptionColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            // Figma: each match sits on a small filled chip (2dp radius, 2dp/1dp padding).
            Text(
                text = highlightedText,
                fontFamily = RobotoMono,
                fontSize = 12.sp,
                color = MaterialTheme.appColors.onboardingBodyColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { snippetLayout = it },
                modifier = Modifier.drawBehind {
                    val layout = snippetLayout ?: return@drawBehind
                    if (layout.lineCount == 0) return@drawBehind
                    val visibleEnd = layout.getLineEnd(0, visibleEnd = true)
                    val horizontalPadding = 2.dp.toPx()
                    val verticalPadding = 1.dp.toPx()
                    val top = layout.getLineTop(0) - verticalPadding
                    val height = layout.getLineBottom(0) - layout.getLineTop(0) + verticalPadding * 2
                    highlightRanges.forEach { range ->
                        if (range.first >= visibleEnd) return@forEach
                        val startBox = layout.getBoundingBox(range.first)
                        val endBox = layout.getBoundingBox(minOf(range.last, visibleEnd - 1))
                        drawRoundRect(
                            color = highlightBackground,
                            topLeft = Offset(startBox.left - horizontalPadding, top),
                            size = Size(endBox.right - startBox.left + horizontalPadding * 2, height),
                            cornerRadius = CornerRadius(2.dp.toPx())
                        )
                    }
                }
            )
        }
    }
}

private fun findHighlightRanges(text: String, query: String): List<IntRange> {
    val ranges = mutableListOf<IntRange>()
    query.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.forEach { term ->
        var index = text.indexOf(term, 0, ignoreCase = true)
        while (index >= 0) {
            ranges.add(index until index + term.length)
            index = text.indexOf(term, index + term.length, ignoreCase = true)
        }
    }
    return ranges
}

@Composable
private fun GroupConversationView(
    model: SearchResults.GroupConversation,
    onClick: (SearchResults) -> Unit
) {
    val context = LocalContext.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                onClick(model)
            }
    ) {
        val nameString = model.groupRecord.title
        val groupRecipients = model.groupRecord.members.map { Recipient.from(context, it, false) }
        val membersString = groupRecipients.joinToString {
            val address = it.address.serialize()
            it.name ?: "${address.take(4)}...${address.takeLast(4)}"
        }
        GetGroupProfilePicture(
            context = context,
            isOpenGroup = model.groupRecord.isOpenGroup,
            address = Address.fromSerialized(model.groupRecord.encodedId),
            groupRecipients = groupRecipients.map { it.address },
            title = model.groupRecord.title,
            recipient = model.groupRecord.encodedId
        )

        Spacer(modifier = Modifier.width(16.dp))

        Column {
            Text(
                text = nameString,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (model.groupRecord.isClosedGroup) {
                Text(
                    text = membersString,
                    fontFamily = RobotoMono,
                    fontSize = 12.sp,
                    color = MaterialTheme.appColors.onboardingBodyColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun GetGroupProfilePicture(
    context: Context,
    isOpenGroup: Boolean,
    address: Address,
    modifier: Modifier = Modifier,
    groupRecipients: List<Address> = emptyList(),
    title : String? = "",
    recipient: String? = ""
) {
    if (isOpenGroup) {
        val pictureMode = ProfilePictureMode.SmallPicture
        val threadRecipient = Recipient.from(context, address, false)
        val pk = threadRecipient.address.toString()
        val displayName = getUserDisplayName(pk, context)
        ProfilePictureComponent(
            publicKey = pk,
            displayName = displayName,
            containerSize = pictureMode.size,
            pictureMode = pictureMode
        )
    } else {
        val pictureMode = if (groupRecipients.size >= 2)
            ProfilePictureMode.GroupPicture
        else
            ProfilePictureMode.SmallPicture
       /* val pk = groupRecipients.getOrNull(0)?.serialize() ?: ""*/
        val additionalPk = groupRecipients.getOrNull(1)?.serialize() ?: ""
        val additionalDisplay =
            getUserDisplayName(additionalPk, context)

        ProfilePictureComponent(
            publicKey = recipient ?: "",
            displayName = title ?: "",
            additionalPublicKey = additionalPk,
            additionalDisplayName = additionalDisplay,
            containerSize = pictureMode.size,
            pictureMode = pictureMode
        )
    }
}

@Preview
@Composable
private fun SearchViewPreview() {
    BChatTheme {
        Surface {
            SearchView(
                searchQuery = "",
                results = emptyList(),
                onQueryChanged = {},
                onClick = {},
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                isDarkTheme = false
            )
        }
    }
}

@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SearchViewPreviewDark() {
    BChatTheme {
        Surface {
            SearchView(
                searchQuery = "",
                results = emptyList(),
                onQueryChanged = {},
                onClick = {},
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                isDarkTheme = true
            )
        }
    }
}

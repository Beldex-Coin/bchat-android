package io.beldex.bchat.conversation_v2

import androidx.compose.foundation.lazy.items
import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.beldex.libbchat.messaging.contacts.Contact
import com.beldex.libbchat.utilities.recipients.Recipient
import io.beldex.bchat.compose_utils.PrimaryButton
import io.beldex.bchat.compose_utils.OpenSans
import io.beldex.bchat.compose_utils.ProfilePictureComponent
import io.beldex.bchat.compose_utils.ProfilePictureMode
import io.beldex.bchat.compose_utils.RobotoMono
import io.beldex.bchat.compose_utils.appColors
import io.beldex.bchat.dependencies.DatabaseComponent
import io.beldex.bchat.R
import io.beldex.bchat.compose_utils.BChatDimens
import io.beldex.bchat.compose_utils.notchedCornerShape
import io.beldex.bchat.conversation.v2.contact_sharing.capitalizeFirstLetter
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import io.beldex.bchat.compose_utils.BChatLoader
import io.beldex.bchat.util.CustomCheckBox
import io.beldex.bchat.compose_utils.rememberScreenShape
import androidx.compose.runtime.key
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState

@Composable
fun CreateSecretGroup(
    searchQuery: String,
    contacts: List<Recipient>,
    selectedContact: List<String>,
    onEvent: (SecretGroupEvents) -> Unit,
    isLoading: Boolean,
    isCreateEnabled: Boolean,
    onCreateClick: (String) -> Unit
) {
    var groupName by remember { mutableStateOf("") }
    val isLandscape = rememberScreenShape().isLandscape
    val keyboardController = LocalSoftwareKeyboardController.current
    val showLoader = isLoading
    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.load_animation))
    val isPlaying by remember { mutableStateOf(true) }
    val speed by remember { mutableFloatStateOf(1f) }

    val progress by animateLottieCompositionAsState(
        composition,
        iterations = LottieConstants.IterateForever,
        isPlaying = isPlaying,
        speed = speed,
        restartOnPlay = false
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(WindowInsets.ime.asPaddingValues())
    ) {
        val nameField: @Composable () -> Unit = {
            GroupNameField(
                groupName = groupName,
                onGroupNameChange = { groupName = it },
                showLoader = showLoader
            )
        }
        val searchField: @Composable () -> Unit = {
            SearchField(
                searchQuery = searchQuery,
                onSearchQueryChange = { onEvent(SecretGroupEvents.SearchQueryChanged(it)) },
                showLoader = showLoader
            )
        }
        val emptyContacts: @Composable (Modifier) -> Unit = { modifier ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = modifier,
                verticalArrangement = Arrangement.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.no_contacts_empty_state),
                    contentDescription = null,
                    modifier = Modifier.size(width = 202.03.dp, height = 81.445.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.no_contacts_yet),
                    fontFamily = RobotoMono,
                    color = Color(0xFF555555),
                    fontSize = 13.5.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
        val contactRow: @Composable (Recipient) -> Unit = { recipient ->
            GroupContact(
                recipient = recipient,
                isSelected = selectedContact.contains(recipient.address.toString()),
                onSelectionChanged = { contact, isSelected ->
                    onEvent(SecretGroupEvents.RecipientSelectionChanged(contact, isSelected))
                },
                modifier = Modifier
                    .fillMaxWidth()
            )
        }
        val createButton: @Composable () -> Unit = {
            CreateGroupButton(
                groupName = groupName,
                isButtonEnabled = isCreateEnabled,
                onClick = {
                    keyboardController?.hide()
                    onCreateClick(groupName)
                }
            )
        }
        val containerModifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .border(1.dp, MaterialTheme.appColors.pinBoxInactiveBorder)
            .padding(12.dp)

        if (isLandscape) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                nameField()
                Column(modifier = containerModifier) {
                    searchField()
                    Spacer(modifier = Modifier.height(6.dp))
                    if (contacts.isEmpty()) {
                        emptyContacts(Modifier.fillMaxWidth().padding(vertical = 24.dp))
                    } else {
                        contacts.forEach { recipient ->
                            key(recipient.address.toString()) { contactRow(recipient) }
                        }
                    }
                }
                createButton()
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    nameField()
                    Column(modifier = containerModifier.weight(1f)) {
                        searchField()
                        Spacer(modifier = Modifier.height(6.dp))
                        if (contacts.isEmpty()) {
                            emptyContacts(Modifier.fillMaxWidth().weight(1f))
                        } else {
                            // Only the contact list scrolls; the name field and search stay put (N22).
                            LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f)) {
                                items(
                                    count = contacts.size,
                                    key = { index -> contacts[index].address.toString() }
                                ) { index ->
                                    contactRow(contacts[index])
                                }
                            }
                        }
                    }
                }
                createButton()
            }
        }

        if (showLoader) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(color = MaterialTheme.appColors.loaderBackground.copy(alpha = 0.5f))
                    .clickable(enabled = true, onClick = {}),
                contentAlignment = Alignment.Center
            ) {
                BChatLoader(size = 44.dp)
            }
        }
    }
}

@Composable
private fun GroupNameField(
    groupName: String,
    onGroupNameChange: (String) -> Unit,
    showLoader: Boolean
) {
    Box(
        modifier = Modifier.padding(bottom = 5.dp, start = 16.dp, end = 16.dp)
    ) {
        TextField(
            value = groupName,
            placeholder = {
                Text(
                    text = stringResource(R.string.enter_group_name).uppercase(),
                    fontFamily = RobotoMono,
                    fontWeight = FontWeight.Light,
                    fontSize = 12.sp,
                    color = MaterialTheme.appColors.onboardingInputHint
                )
            },
            leadingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_secret_group_users),
                    contentDescription = null,
                    tint = MaterialTheme.appColors.onboardingBodyColor,
                    modifier = Modifier.size(width = 20.dp, height = 15.dp)
                )
            },
            onValueChange = onGroupNameChange,
            enabled = !showLoader,
            singleLine = true,
            keyboardOptions = KeyboardOptions.Default.copy(
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Done
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
                .border(1.dp, MaterialTheme.appColors.pinBoxInactiveBorder),
            shape = RectangleShape,
            colors = TextFieldDefaults.colors(
                unfocusedContainerColor = MaterialTheme.appColors.dialogBackground,
                focusedContainerColor = MaterialTheme.appColors.dialogBackground,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                selectionColors = TextSelectionColors(MaterialTheme.appColors.textSelectionColor, MaterialTheme.appColors.textSelectionColor),
                cursorColor = MaterialTheme.appColors.textSelectionColor
            )
        )
    }
}

@Composable
private fun SearchField(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    showLoader: Boolean
) {
    // Figma: 48dp box, 15dp search icon 12dp from the edge, text 11dp after the icon.
    BasicTextField(
        value = searchQuery,
        onValueChange = onSearchQueryChange,
        enabled = !showLoader,
        singleLine = true,
        textStyle = TextStyle(
            fontFamily = RobotoMono,
            fontSize = 14.sp,
            color = MaterialTheme.appColors.editTextColor
        ),
        cursorBrush = SolidColor(MaterialTheme.appColors.textSelectionColor),
        keyboardOptions = KeyboardOptions.Default.copy(
            keyboardType = KeyboardType.Text,
            imeAction = ImeAction.Done
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(MaterialTheme.appColors.searchFieldBackground)
            .border(1.dp, MaterialTheme.appColors.optionBorder),
        decorationBox = { innerTextField ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_search_secret_group),
                    contentDescription = stringResource(R.string.search_contact),
                    tint = MaterialTheme.appColors.onboardingInputHint,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(11.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = stringResource(R.string.search_contact).uppercase(),
                            fontFamily = RobotoMono,
                            fontWeight = FontWeight.Light,
                            fontSize = 12.sp,
                            maxLines = 1,
                            color = MaterialTheme.appColors.onboardingInputHint
                        )
                    }
                    innerTextField()
                }
                if (searchQuery.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = stringResource(R.string.clear),
                        tint = MaterialTheme.appColors.onboardingInputHint,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { onSearchQueryChange("") }
                    )
                }
            }
        }
    )
}

@Composable
private fun CreateGroupButton(
    groupName: String,
    isButtonEnabled: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        PrimaryButton(
            onClick = { if (isButtonEnabled) onClick() },
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .height(54.dp),
            shape = notchedCornerShape(BChatDimens.NotchLarge),
            enabled = groupName.isNotEmpty(),
            containerColor = MaterialTheme.appColors.onboardingPrimaryButtonBackground,
            contentColor = MaterialTheme.appColors.backgroundColor,
            disabledContainerColor = MaterialTheme.appColors.onboardingPrimaryButtonDisabledBackground,
            disabledContentColor = MaterialTheme.appColors.onboardingPrimaryButtonDisabledText
        ) {
            Text(
                text = stringResource(id = R.string.create),
                fontFamily = OpenSans,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp
            )
        }
    }
}

@Composable
private fun GroupContact(
    recipient: Recipient,
    isSelected: Boolean,
    onSelectionChanged: (Recipient, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val publicKey = recipient.address.toString()

    val rememberedProfile by remember(publicKey) {
        mutableStateOf(publicKey)
    }

    Box(
        modifier = modifier
            .padding(bottom = 8.dp)
            .background(
                color = if (isSelected) MaterialTheme.appColors.dialogBackground else Color.Transparent,
                shape = notchedCornerShape(BChatDimens.NotchMedium)
            )
            .then(
                if (isSelected) Modifier.border(
                    width = 0.5.dp,
                    color = MaterialTheme.appColors.userDetailsConfirmBackground,
                    shape = notchedCornerShape(BChatDimens.NotchMedium)
                ) else Modifier
            )
            .clickable {
                onSelectionChanged(recipient, !isSelected)
            }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        ) {
            Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)) {
                ProfilePictureComponent(
                    publicKey = rememberedProfile,
                    displayName = recipient.name.toString(),
                    containerSize = 36.dp,
                    pictureMode = ProfilePictureMode.SmallPicture
                )
            }

            Text(
                text = recipient.name?.capitalizeFirstLetter()
                    ?: recipient.address.toString().capitalizeFirstLetter(),
                textAlign = TextAlign.Start,
                fontFamily = OpenSans,
                color = MaterialTheme.appColors.editTextColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            CustomCheckBox(
                checked = isSelected,
                onCheckedChange = { onSelectionChanged(recipient, it) },
                modifier = Modifier.padding(end = 16.dp)
            )
        }
    }
}

fun getUserDisplayName(publicKey: String, context: Context): String {
    val contact =
        DatabaseComponent.get(context).bchatContactDatabase().getContactWithBchatID(publicKey)
    return contact?.displayName(Contact.ContactContext.REGULAR, context) ?: publicKey
}

/*@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun CreateSecretGroupScreenPreview() {
    BChatPreviewContainer {
        CreateSecretGroup(
            searchQuery = "",
            contacts = emptyList(),
            selectedContact = emptyList(),
            onEvent = {}
        )
    }
}

@Preview(uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
fun CreateSecretGroupScreenPreviewLight() {
    BChatPreviewContainer {
        CreateSecretGroup(
            searchQuery = "",
            contacts = emptyList(),
            selectedContact = emptyList(),
            onEvent = {}
        )
    }
}*/


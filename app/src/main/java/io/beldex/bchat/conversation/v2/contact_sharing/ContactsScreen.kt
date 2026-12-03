package io.beldex.bchat.conversation.v2.contact_sharing

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.beldex.bchat.R
import androidx.compose.foundation.border
import io.beldex.bchat.compose_utils.notchedCornerShape
import io.beldex.bchat.compose_utils.RobotoMono
import io.beldex.bchat.onboarding.ui.OnboardingTopBar
import io.beldex.bchat.compose_utils.BChatTheme
import io.beldex.bchat.compose_utils.PrimaryButton
import io.beldex.bchat.compose_utils.appColors
import io.beldex.bchat.database.model.ThreadRecord
import io.beldex.bchat.util.UiMode
import io.beldex.bchat.util.UiModeUtilities
import io.beldex.bchat.compose_utils.BChatDimens

@Composable
fun ContactsScreen(
    searchQuery: String,
    contacts: List<ThreadRecord>,
    selectedContacts: List<ThreadRecord>,
    onQueryChanged: (String) -> Unit,
    onSend: (List<ThreadRecord>) -> Unit,
    contactChanged: (ThreadRecord, Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false
) {
    val isDarkTheme = UiModeUtilities.getUserSelectedUiMode(LocalContext.current) == UiMode.NIGHT
    Scaffold(
        topBar = {
            OnboardingTopBar(
                title = stringResource(R.string.share_contacts),
                onBackClick = onBack
            )
        },
        bottomBar = {
            if (contacts.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.appColors.createButtonBackground)
                        .padding(horizontal = 21.dp, vertical = 15.dp)
                        .imePadding(),
                    contentAlignment = Alignment.Center,
                ) {
                    PrimaryButton(
                        onClick = { onSend(selectedContacts) },
                        enabled = selectedContacts.isNotEmpty(),
                        shape = notchedCornerShape(BChatDimens.NotchLarge),
                        containerColor = MaterialTheme.appColors.onboardingPrimaryButtonBackground,
                        contentColor = MaterialTheme.appColors.backgroundColor,
                        disabledContainerColor = MaterialTheme.appColors.onboardingPrimaryButtonDisabledBackground,
                        disabledContentColor = MaterialTheme.appColors.onboardingPrimaryButtonDisabledText,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                    ) {
                        Text(
                            text = stringResource(id = R.string.conversation_activity__send),
                            fontFamily = RobotoMono,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp
                        )
                    }
                }
            }
        },
        containerColor = Color.Transparent,
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->

        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(horizontal = 14.dp, vertical = 13.dp)
                .fillMaxSize()
                .border(1.dp, MaterialTheme.appColors.pinBoxInactiveBorder)
                .padding(13.dp)
        ) {
            BasicTextField(
                value = searchQuery,
                onValueChange = onQueryChanged,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.appColors.editTextColor
                ),
                cursorBrush = SolidColor(MaterialTheme.appColors.primaryButtonColor),
                keyboardOptions = KeyboardOptions.Default.copy(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Done
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .background(MaterialTheme.appColors.dialogBackground)
                    .border(1.dp, MaterialTheme.appColors.pinBoxInactiveBorder),
                decorationBox = { innerTextField ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_search_secret_group),
                            contentDescription = stringResource(R.string.search_contact),
                            tint = MaterialTheme.appColors.disabledButtonText,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(11.dp))
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = stringResource(id = R.string.search_contact),
                                    maxLines = 1,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.appColors.inputHintColor
                                    )
                                )
                            }
                            innerTextField()
                        }
                        if (searchQuery.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "clear",
                                tint = MaterialTheme.appColors.secondaryContentColor,
                                modifier = Modifier.clickable {
                                    onQueryChanged("")
                                }
                            )
                        }
                    }
                }
            )

            Spacer(modifier = Modifier.height(16.dp))
            if (isLoading) {
                // Contacts are still being read; show nothing instead of an empty state.
            } else if (contacts.isEmpty()) {
                if (searchQuery.isNotEmpty()) {
                    Text(
                        text = stringResource(id = R.string.no_such_contact_found),
                        color = MaterialTheme.appColors.editTextColor,
                        fontFamily = RobotoMono,
                        fontSize = 14.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.appColors.cardTileBackground)
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    )
                    Box(
                        modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_share_contact_no_result),
                            contentDescription = stringResource(id = R.string.no_such_contact_found),
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(
                                if (isDarkTheme)
                                    R.drawable.share_no_contact_yet
                                else
                                    R.drawable.share_no_contact_yet_light
                            ),
                            contentDescription = "no contact yet",
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f, fill = true)
                ) {
                    items(
                        contacts.size,
                        key = { index -> contacts[index].recipient.address }
                    ) { index ->
                        val contact = contacts[index]
                        ContactItem(
                            isSharing = true,
                            contact = contact,
                            isSelected = selectedContacts.any { c ->
                                c.threadId == contact.threadId
                            },
                            contactChanged = { c, isSelected ->
                                c?.let {
                                    contactChanged(c, isSelected)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun ContactsScreenPreview() {
    BChatTheme {
        ContactsScreen(
            searchQuery = "",
            contacts = emptyList(),
            selectedContacts = emptyList(),
            onQueryChanged = {},
            contactChanged = {_, _ -> },
            onBack = {},
            onSend = {}
        )
    }
}
package io.beldex.bchat.conversation.v2.contact_sharing

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.beldex.bchat.R
import io.beldex.bchat.compose_utils.BChatTheme
import io.beldex.bchat.compose_utils.NotchCorner
import io.beldex.bchat.compose_utils.NotchedAvatarShape
import io.beldex.bchat.compose_utils.singleCornerCutShape
import io.beldex.bchat.compose_utils.OutlineLight
import io.beldex.bchat.compose_utils.ProfilePictureComponent
import io.beldex.bchat.compose_utils.isBnsVerified
import io.beldex.bchat.compose_utils.BnsVerifiedBadge
import io.beldex.bchat.compose_utils.ProfilePictureMode
import io.beldex.bchat.compose_utils.TextColor
import io.beldex.bchat.dependencies.DatabaseComponent
import io.beldex.bchat.util.shortNameAndAddress
import androidx.compose.ui.geometry.Size
import io.beldex.bchat.compose_utils.BChatDimens
import io.beldex.bchat.compose_utils.RobotoMono
import io.beldex.bchat.compose_utils.notchedCornerShape

@Composable
fun SharedContactView(
    contacts: List<ContactModel>,
    timeStamp: String,
    modifier: Modifier = Modifier,
    columnModifier: Modifier = Modifier,
    backgroundColor: Color = Color.DarkGray,
    titleColor: Color = Color.White,
    subtitleColor: Color = OutlineLight,
    isQuoted: Boolean = false,
    isOutgoing: Boolean = false,
    searchQuery: String = "",
    hasResult: Boolean = false,
    showTimestamp: Boolean = true
) {
    val numberOfContacts = flattenData(contacts[0].address.serialize())
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val cardWidth = if (isLandscape) 0.35f else 0.7f

    Column(
        horizontalAlignment = if (isOutgoing) Alignment.End else Alignment.Start,
        modifier = columnModifier
    ) {
        Card(
            shape = notchedCornerShape(BChatDimens.NotchMedium),
            colors =CardDefaults.cardColors(
                containerColor = Color.Transparent
            ),
            modifier=Modifier
                .fillMaxWidth(cardWidth),
        ) {
            Column {
                SharedContactContent(
                    contacts = contacts,
                    titleColor = titleColor,
                    subtitleColor = subtitleColor,
                    backgroundColor = backgroundColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 10.dp, top = 8.dp),
                    searchQuery = searchQuery,
                    isOutgoing = isOutgoing,
                    hasResult = hasResult
                )
                Spacer(modifier = Modifier.height(28.dp))
                HorizontalDivider(
                    modifier = Modifier.fillMaxWidth(),
                    thickness = 0.5.dp,
                    color = colorResource(if (isOutgoing) R.color.contact_card_divider_outgoing else R.color.contact_card_divider_incoming)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = if (isOutgoing) 16.dp else 12.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (numberOfContacts.size > 1) stringResource(R.string.view_all) else stringResource(R.string.message_now),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = colorResource(R.color.contact_card_action_text),
                            fontFamily = RobotoMono,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp
                        )
                    )
                    if (numberOfContacts.size == 1) {
                        Icon(
                            painter = painterResource(R.drawable.ic_baseline_send_24),
                            contentDescription = null,
                            tint = colorResource(R.color.contact_card_action_text),
                            modifier = Modifier.padding(start = 6.dp).size(10.dp)
                        )
                    }
                }
            }
        }
        if (showTimestamp) Text(
            text = timeStamp,
            style = MaterialTheme.typography.bodySmall.copy(
                color = colorResource(if (isOutgoing) R.color.timestamp_out else R.color.timestamp_in),
                fontSize = 11.sp
            ),
            modifier = Modifier
                .fillMaxWidth(cardWidth)
                .padding(top = if (isQuoted) 3.dp else 8.dp, bottom = 3.dp, start = 8.dp, end = 8.dp)
        )

    }
}

@Composable
fun SharedContactContent(
    contacts: List<ContactModel>,
    modifier: Modifier = Modifier,
    titleColor: Color = Color.White,
    backgroundColor : Color,
    subtitleColor: Color = TextColor,
    searchQuery: String = "",
    isOutgoing: Boolean = false,
    hasResult: Boolean = false
) {
    val context = LocalContext.current

    data class ContactDisplay(val name: String, val address: String)

    val contactList: List<ContactDisplay> = contacts.firstOrNull()?.let { contact ->
        val names = flattenData(contact.name)
        val addresses = flattenData(contact.address.serialize())
        names.zip(addresses) { name, address -> ContactDisplay(name, address) }
    } ?: emptyList()

    val displayName = when (contactList.size) {
        0 -> context.getString(R.string.no_name)
        1 -> contactList[0].name.capitalizeFirstLetter()
        else -> {
            val othersCount = contactList.size - 1
            context.resources.getQuantityString(
                R.plurals.contact_others,
                othersCount,
                shortNameAndAddress(contactList[0].name, contactList[0].address),
                othersCount
            )
        }
    }


    val addressString by remember(contactList) {
        val address = if (contactList.isNotEmpty()) {
            val first = contactList.first().address
            val last = contactList.last().address
            if(first.length >= 7 && last.length >= 7) {
                "${first.take(7)}.........${last.takeLast(7)}"
            } else {
                "${first}.........${last}"
            }
        } else ""
        mutableStateOf(address)
    }

    fun getUserIsBNSHolderStatus(publicKey: String): Boolean? {
        return DatabaseComponent.get(context)
            .bchatContactDatabase()
            .getContactWithBchatID(publicKey)
            ?.isBnsHolder
    }

    val innerBackground = colorResource(R.color.contact_card_inner_background)
    val innerBar = colorResource(R.color.contact_card_inner_bar)
    Row(
        modifier = modifier
            .heightIn(min = 52.dp)
            .background(innerBackground, singleCornerCutShape(8.dp, NotchCorner.TopRight))
            // 3dp accent bar on the tile's left edge (Figma 7546:16817)
            .drawBehind { drawRect(innerBar, size = Size(3.dp.toPx(), size.height)) }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(0.8f)) {
            val annotatedDisplayName = highlightText(
                fullText = displayName.ifEmpty { contactList.firstOrNull()?.address.orEmpty() },
                query = searchQuery,
                highlightBackground = if(isOutgoing) Color(0xFF000000) else Color(0xFF4B4B64),
                hasResult = hasResult
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(R.drawable.ic_contact_person),
                    contentDescription = "shared contact person",
                    tint = subtitleColor,
                    modifier = Modifier.size(12.dp)
                )

                Spacer(modifier = Modifier.width(5.dp))

                Text(
                    text = annotatedDisplayName,
                    style = MaterialTheme.typography.titleSmall.copy(color = titleColor, lineHeight = 15.0.sp),
                    maxLines = if(contactList.size >= 2) 2 else 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if(contactList.size < 2) {
                Spacer(modifier = Modifier.height(4.dp))
                if(contactList.isNotEmpty()) {
                    Text(
                        text = addressString,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall.copy(color = subtitleColor, lineHeight = 15.0.sp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        if (contactList.isNotEmpty()) {
            val avatarBorder = innerBackground
            Box {
                contactList.getOrNull(1)?.let { second ->
                    key(second.address) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 3.dp, y = (-3).dp)
                                .size(30.dp)
                        ) {
                            ProfilePictureComponent(
                                publicKey=second.address,
                                displayName=second.name,
                                containerSize=30.dp,
                                pictureMode=ProfilePictureMode.SmallPicture,
                                showBnsBadge = false,
                                modifier=Modifier
                                    .size(30.dp)
                                    .clip(NotchedAvatarShape)
                                    .border(1.dp, avatarBorder, NotchedAvatarShape)
                            )
                            if (isBnsVerified(context, second.address)) {
                                BnsVerifiedBadge(containerSize = 30.dp, small = true, modifier = Modifier.align(Alignment.BottomEnd))
                            }
                        }
                    }
                }

                contactList.getOrNull(0)?.let { first ->
                    key(first.address) {
                        Box(modifier = Modifier.size(38.dp)) {
                            ProfilePictureComponent(
                                publicKey=first.address,
                                displayName=first.name,
                                containerSize=38.dp,
                                pictureMode=ProfilePictureMode.SmallPicture,
                                showBnsBadge = false,
                                modifier=Modifier
                                    .size(38.dp)
                                    .clip(NotchedAvatarShape)
                                    .border(1.dp, avatarBorder, NotchedAvatarShape)
                            )
                            if (isBnsVerified(context, first.address)) {
                                BnsVerifiedBadge(containerSize = 38.dp, small = true, modifier = Modifier.align(Alignment.BottomEnd))
                            }
                        }
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(Color.Green, RoundedCornerShape(100))
            )
        }
    }
}

fun highlightText(
    fullText: String,
    query: String,
    highlightBackground: Color,
    hasResult : Boolean,
    highlightTextColor: Color = Color.White
): AnnotatedString {
    if (query.isBlank() || !hasResult) return AnnotatedString(fullText)

    val lowerFullText = fullText.lowercase()
    val lowerQuery = query.lowercase()

    return buildAnnotatedString {
        var startIndex = 0
        while (true) {
            val index = lowerFullText.indexOf(lowerQuery, startIndex)
            if (index == -1) {
                append(fullText.substring(startIndex))
                break
            }

            append(fullText.substring(startIndex, index))

            withStyle(
                style = SpanStyle(
                    background = highlightBackground,
                    color = highlightTextColor
                )
            ) {
                append(fullText.substring(index, index + query.length))
            }
            startIndex = index + query.length
        }
    }
}



@Preview
@Composable
private fun SharedContactViewPreview() {
    BChatTheme {
        SharedContactView(
            contacts = listOf(),
            timeStamp = ""
        )
    }
}

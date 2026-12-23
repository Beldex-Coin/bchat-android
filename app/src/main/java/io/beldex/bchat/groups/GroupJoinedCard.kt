package io.beldex.bchat.groups

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.beldex.libbchat.utilities.GroupUtil
import io.beldex.bchat.R
import io.beldex.bchat.compose_utils.BChatDimens
import io.beldex.bchat.compose_utils.OpenSans
import io.beldex.bchat.compose_utils.ProfilePictureComponent
import io.beldex.bchat.compose_utils.ProfilePictureMode
import io.beldex.bchat.compose_utils.RobotoMono
import io.beldex.bchat.compose_utils.NotchCorner
import io.beldex.bchat.compose_utils.notchedCornerShape
import io.beldex.bchat.compose_utils.singleCornerCutShape
import io.beldex.bchat.compose_utils.appColors

/**
 * Figma "You Joined BChat" / "You Created My secret group": a notched card shown in a brand-new
 * group chat with the group picture, a green group name, the group kind with its member count and
 * the time it happened.
 */
@Composable
fun GroupJoinedCard(
    verb: String,
    groupName: String,
    kind: String,
    memberCount: String,
    whenText: String,
    publicKey: String,
    modifier: Modifier = Modifier
) {
    // Figma card: 28dp cuts, 20% dark fill so the chat background shows through, 24dp/15dp padding.
    val shape = notchedCornerShape(28.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.appColors.messageRequestItemBackground.copy(alpha = 0.2f), shape)
            .border(0.5.dp, MaterialTheme.appColors.userDetailsConfirmBackground, shape)
            .padding(vertical = 24.dp, horizontal = 15.dp)
    ) {
        val isSecretGroup = GroupUtil.isClosedGroup(publicKey)
        val tileShape = singleCornerCutShape(BChatDimens.NotchMedium, NotchCorner.TopRight)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(56.dp)
                .background(MaterialTheme.appColors.cardTileBackground, tileShape)
                .border(1.dp, colorResource(R.color.contact_card_inner_bar), tileShape)
        ) {
            if (isSecretGroup) {
                Image(
                    painter = painterResource(R.drawable.ic_group_created_secret),
                    contentDescription = null,
                    modifier = Modifier.size(34.dp)
                )
            } else {
                ProfilePictureComponent(
                    publicKey = publicKey,
                    displayName = groupName,
                    containerSize = 40.dp,
                    pictureMode = ProfilePictureMode.SmallPicture
                )
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = buildAnnotatedString {
                append("$verb ")
                withStyle(SpanStyle(color = MaterialTheme.appColors.userDetailsBchatIdText)) { append(groupName) }
            },
            color = MaterialTheme.appColors.editTextColor,
            fontFamily = OpenSans,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "$kind · $memberCount",
            color = MaterialTheme.appColors.callEncryptedText,
            fontFamily = RobotoMono,
            fontSize = 13.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(17.dp))
        Text(
            text = whenText,
            color = MaterialTheme.appColors.emptyStateContent,
            fontFamily = RobotoMono,
            fontSize = 12.sp,
            textAlign = TextAlign.Center
        )
    }
}

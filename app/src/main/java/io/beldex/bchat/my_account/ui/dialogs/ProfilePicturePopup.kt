package io.beldex.bchat.my_account.ui.dialogs

import android.util.Log
import androidx.compose.foundation.BorderStroke
import io.beldex.bchat.compose_utils.NotchedAvatarShape
import io.beldex.bchat.compose_utils.CloseTile
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.beldex.libbchat.avatars.ProfileContactPhoto
import com.beldex.libbchat.utilities.Address
import com.beldex.libbchat.utilities.recipients.Recipient
import io.beldex.bchat.compose_utils.DialogContainer
import io.beldex.bchat.compose_utils.OpenSans
import io.beldex.bchat.compose_utils.ProfilePictureComponent
import io.beldex.bchat.compose_utils.ProfilePictureMode
import io.beldex.bchat.compose_utils.appColors
import io.beldex.bchat.R
import io.beldex.bchat.compose_utils.notchedCornerShape
import io.beldex.bchat.compose_utils.PrimaryButton
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Arrangement
import io.beldex.bchat.compose_utils.BChatDimens

@Composable
fun ProfilePicturePopup(
    publicKey: String,
    displayName: String,
    onDismissRequest: () -> Unit,
    closePopUP: () -> Unit,
    removePicture: () -> Unit,
    uploadPicture: () -> Unit
) {
    val context = LocalContext.current
    var profilePictureStatus by remember {
        mutableStateOf(true)
    }
    val recipient = Recipient.from(context, Address.fromSerialized(publicKey), false)
    val signalProfilePicture = recipient.contactPhoto
    val avatar = (signalProfilePicture as? ProfileContactPhoto)?.avatarObject
    val avatar1 = (signalProfilePicture as? ProfileContactPhoto)?.hashCode()
    Log.d("Profile_Picture-> ","$avatar1,$avatar")
    if (signalProfilePicture != null && avatar != "0" && avatar != "") {
        profilePictureStatus = true
        Log.d("Profile_Picture-> ","Profile is there")
    }else{
        profilePictureStatus = false
        Log.d("Profile_Picture-> ","Profile is not there")
    }
    DialogContainer(
        dismissOnBackPress = true,
        dismissOnClickOutside = true,
        onDismissRequest = onDismissRequest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
            ) {
                Text(
                    text = stringResource(id = R.string.activity_settings_profile_picture),
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = MaterialTheme.appColors.editTextColor,
                        fontFamily = OpenSans
                    ),
                    textAlign = TextAlign.Start,
                    modifier = Modifier
                        .fillMaxWidth()
                )
                CloseTile(
                    onClick = { closePopUP() },
                    modifier = Modifier.align(Alignment.TopEnd)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
            ) {
                Box {
                    Box(
                        modifier = Modifier
                            .size(ProfilePictureMode.LargePicture.size)
                            .clip(NotchedAvatarShape)
                            .background(MaterialTheme.appColors.selectedItemBackground)
                            .border(1.dp, MaterialTheme.appColors.optionBorder, NotchedAvatarShape)
                    ) {
                        ProfilePictureComponent(
                            publicKey = publicKey,
                            displayName = displayName,
                            containerSize = ProfilePictureMode.LargePicture.size,
                            pictureMode = ProfilePictureMode.LargePicture
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .align(Alignment.BottomEnd)
                            .background(MaterialTheme.appColors.cameraBadgeBackground)
                            .clickable { uploadPicture() }
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_camera_edit),
                            contentDescription = stringResource(id = R.string.activity_settings_profile_picture),
                            tint = MaterialTheme.appColors.callContentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
            ) {
                if (profilePictureStatus) PrimaryButton(
                    onClick = removePicture,
                    enabled = profilePictureStatus,
                    shape = notchedCornerShape(BChatDimens.NotchMedium),
                    containerColor = MaterialTheme.appColors.dialogBackground,
                    contentColor = MaterialTheme.appColors.editTextColor,
                    // Same dark notched look in both states (Figma); only the label dims when there is nothing to remove.
                    disabledContainerColor = MaterialTheme.appColors.dialogBackground,
                    disabledContentColor = MaterialTheme.appColors.editTextColor.copy(alpha = 0.4f),
                    border = BorderStroke(1.dp, MaterialTheme.appColors.onboardingSecondaryButtonBorder),
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.weight(1.13f).height(52.dp)
                ) {
                    // Centred so a label that wraps on a narrow screen or in another language stays aligned.
                    Text(
                        text = stringResource(id = R.string.activity_settings_remove),
                        fontFamily = OpenSans,
                        fontWeight = FontWeight.Normal,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }

                PrimaryButton(
                    onClick = uploadPicture,
                    shape = notchedCornerShape(BChatDimens.NotchMedium),
                    containerColor = MaterialTheme.appColors.dialogPositiveButtonBackground,
                    contentColor = MaterialTheme.appColors.dialogPositiveButtonText,
                    border = BorderStroke(1.4.dp, MaterialTheme.appColors.dialogPositiveButtonBorder),
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.weight(1f).height(52.dp)
                ) {
                    Text(
                        text = stringResource(id = R.string.save),
                        fontFamily = OpenSans,
                        fontWeight = FontWeight.Normal,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }
        }
    }
}

@Preview
@Composable
fun ProfilePicturePopupPreview() {
    ProfilePicturePopup(
        publicKey = "",
        displayName = "Demo Account",
        onDismissRequest = {},
        closePopUP = {},
        removePicture = {},
        uploadPicture = {}
    )
}
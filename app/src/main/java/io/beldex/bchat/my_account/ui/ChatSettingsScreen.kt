package io.beldex.bchat.my_account.ui

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.preference.PreferenceManager
import com.beldex.libbchat.utilities.TextSecurePreferences
import io.beldex.bchat.compose_utils.BChatTheme
import io.beldex.bchat.compose_utils.OpenSans
import io.beldex.bchat.compose_utils.appColors
import io.beldex.bchat.R
import io.beldex.bchat.my_account.ui.dialogs.TrimLengthDialog
import io.beldex.bchat.my_account.ui.dialogs.TrimNowDialog
import io.beldex.bchat.util.Trimmer
import androidx.compose.ui.graphics.RectangleShape

@Composable
fun ChatSettingsScreen(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var enterKeySends by remember {
        mutableStateOf(TextSecurePreferences.isEnterSendsEnabled(context))
    }
    val sharedPreferences = remember { PreferenceManager.getDefaultSharedPreferences(context) }
    var keepChatsArchived by remember {
        mutableStateOf(sharedPreferences.getBoolean("is_keep_archive_chat", false))
    }
    var trimEnabled by remember {
        mutableStateOf(TextSecurePreferences.isThreadLengthTrimmingEnabled(context))
    }
    var trimLength by remember {
        mutableStateOf(TextSecurePreferences.getThreadTrimLength(context))
    }
    var showTrimLengthDialog by remember { mutableStateOf(false) }
    var showTrimNowDialog by remember { mutableStateOf(false) }

    if (showTrimLengthDialog) {
        TrimLengthDialog(
            currentLength = trimLength,
            onSave = { length ->
                sharedPreferences.edit().putString(TextSecurePreferences.THREAD_TRIM_LENGTH, length.toString()).apply()
                trimLength = length
                showTrimLengthDialog = false
            },
            onDismiss = { showTrimLengthDialog = false }
        )
    }
    if (showTrimNowDialog) {
        TrimNowDialog(
            limit = trimLength,
            onConfirm = {
                Trimmer.trimAllThreads(context, trimLength)
                showTrimNowDialog = false
            },
            onDismiss = { showTrimNowDialog = false }
        )
    }
    Column(
        modifier = modifier.verticalScroll(rememberScrollState())
    ) {
        Text(
            text = stringResource(id = R.string.chat),
            style = MaterialTheme.typography.titleMedium.copy(
                color = MaterialTheme.appColors.editTextColor,
                fontFamily = OpenSans,
                fontWeight = FontWeight(600),
                fontSize = 16.sp
            ),
            modifier = Modifier
                .padding(start = 6.dp, end = 6.dp, bottom = 8.dp)
        )

        Card(
            colors = CardDefaults.cardColors(
                containerColor = Color.Transparent
            ),
            shape = RectangleShape,
            border = BorderStroke(1.dp, MaterialTheme.appColors.pinBoxInactiveBorder),
            modifier = Modifier
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                SettingsItem(
                    settingTitle = stringResource(id = R.string.preferences__pref_enter_sends_title),
                    settingIcon = painterResource(id = R.drawable.ic_enter_key),
                    isEnabled = enterKeySends,
                    onSwitchChanged = { checked ->
                        enterKeySends = checked
                        TextSecurePreferences.setEnterSendsEnabled(context, checked)
                    },
                    modifier = Modifier
                        .fillMaxWidth(),
                )

                /*Spacer(modifier = Modifier.height(16.dp))

                SettingsItem(
                    settingTitle = stringResource(id = R.string.preferences_chats__font_size),
                    painterResource(id = R.drawable.ic_fonts),
                    containsSwitch = false,
                    modifier = Modifier
                        .fillMaxWidth(),
                )*/
            }
        }

        Text(
            text = stringResource(R.string.message_timing),
            style = MaterialTheme.typography.titleMedium.copy(
                color = MaterialTheme.appColors.editTextColor,
                fontFamily = OpenSans,
                fontWeight = FontWeight(600),
                fontSize = 16.sp
            ),
            modifier = Modifier
                .padding(start = 6.dp, end = 6.dp, top = 26.dp, bottom = 12.dp)
        )

        Card(
            colors = CardDefaults.cardColors(
                containerColor = Color.Transparent
            ),
            shape = RectangleShape,
            border = BorderStroke(1.dp, MaterialTheme.appColors.pinBoxInactiveBorder),
            modifier = Modifier
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                SettingsItem(
                    settingTitle = stringResource(R.string.preferences__delete_old_messages),
                    settingIcon = painterResource(id = R.drawable.ic_delete_old),
                    isEnabled = trimEnabled,
                    onSwitchChanged = { checked ->
                        trimEnabled = checked
                        sharedPreferences.edit().putBoolean(TextSecurePreferences.THREAD_TRIM_ENABLED, checked).apply()
                    },
                    modifier = Modifier
                        .fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(16.dp))

                SettingsItem(
                    settingTitle = stringResource(R.string.preferences__conversation_length_limit),
                    painterResource(id = R.drawable.ic_conversation_length),
                    containsSwitch = false,
                    rowEnabled = trimEnabled,
                    settingDesc = pluralStringResource(
                        id = R.plurals.ApplicationPreferencesActivity_messages_per_conversation,
                        count = trimLength,
                        trimLength
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = trimEnabled) { showTrimLengthDialog = true },
                )

                Spacer(modifier = Modifier.height(24.dp))

                SettingsItem(
                    settingTitle = stringResource(R.string.preferences__trim_all_conversations_now),
                    painterResource(id = R.drawable.ic_trim_conversation),
                    containsSwitch = false,
                    rowEnabled = trimEnabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = trimEnabled) { showTrimNowDialog = true },
                )
            }
        }

        Text(
            text = stringResource(R.string.archive_chat),
            style = MaterialTheme.typography.titleMedium.copy(
                color = MaterialTheme.appColors.editTextColor,
                fontFamily = OpenSans,
                fontWeight = FontWeight(600),
                fontSize = 16.sp
            ),
            modifier = Modifier
                .padding(start = 6.dp, end = 6.dp, top = 26.dp, bottom = 13.dp)
        )

        Card(
            colors = CardDefaults.cardColors(
                containerColor = Color.Transparent
            ),
            shape = RectangleShape,
            border = BorderStroke(1.dp, MaterialTheme.appColors.pinBoxInactiveBorder),
            modifier = Modifier
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                SettingsItem(
                    settingTitle = stringResource(R.string.keep_chats_archived),
                    settingIcon = painterResource(id = R.drawable.ic_keep_archived),
                    isEnabled = keepChatsArchived,
                    settingDesc = stringResource(R.string.keep_chats_archived_subtitle),
                    onSwitchChanged = { checked ->
                        keepChatsArchived = checked
                        sharedPreferences.edit().putBoolean("is_keep_archive_chat", checked).apply()
                    },
                    modifier = Modifier
                        .fillMaxWidth(),
                )
            }
        }
    }
}

@Preview
@Composable
fun ChatSettingsScreenPreview() {
    BChatTheme {
        ChatSettingsScreen()
    }
}

@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun ChatSettingsScreenPreviewDark() {
    BChatTheme {
        ChatSettingsScreen()
    }
}
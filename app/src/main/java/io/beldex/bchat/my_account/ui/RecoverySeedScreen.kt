package io.beldex.bchat.my_account.ui

import android.app.Activity
import android.view.WindowManager
import android.content.Intent
import android.os.SystemClock
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.beldex.bchat.R
import io.beldex.bchat.compose_utils.PrimaryButton
import io.beldex.bchat.compose_utils.appColors
import io.beldex.bchat.util.UiMode
import io.beldex.bchat.util.UiModeUtilities
import io.beldex.bchat.util.copyToClipBoard
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.RectangleShape
import com.beldex.libbchat.utilities.TextSecurePreferences
import io.beldex.bchat.compose_utils.BChatDimens
import io.beldex.bchat.compose_utils.OpenSans
import io.beldex.bchat.compose_utils.RobotoMono
import io.beldex.bchat.compose_utils.notchedCornerShape

@Composable
fun RecoverySeedScreen(
    markedAsSafe: Boolean,
    verifyPin: () -> Unit,
    modifier: Modifier = Modifier,
    seed: String? = null
) {
    if (markedAsSafe) {
        RecoverySeedView(
            seed = seed ?: "",
            modifier = modifier
        )
    } else {
        RecoveryWarningView(
            verifyPin = verifyPin,
            modifier = modifier
        )
    }
}

@Composable
fun RecoverySeedView(
    seed: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDarkTheme = UiModeUtilities.getUserSelectedUiMode(LocalContext.current) == UiMode.NIGHT
    val activity = (context as? Activity)
    // The seed itself stays protected from screenshots, but only while this screen is showing.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(activity, lifecycleOwner) {
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (activity != null && !TextSecurePreferences.isScreenSecurityEnabled(activity)) {
                activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
    }
    val copyToClipBoard: () -> Unit = {
        context.copyToClipBoard("Seed", seed)
    }
    // "Save" works like the onboarding seed screen: hand the seed to the share sheet so the user can
    // keep it in a notes app, a password manager or a file. Ignore double taps within a second.
    var lastSaveClickTime by remember { mutableLongStateOf(0L) }
    val saveSeed: () -> Unit = {
        val now = SystemClock.elapsedRealtime()
        if (now - lastSaveClickTime >= 1000) {
            lastSaveClickTime = now
            val intent = Intent(Intent.ACTION_SEND).apply {
                putExtra(Intent.EXTRA_TEXT, seed)
                type = "text/plain"
            }
            context.startActivity(Intent.createChooser(intent, context.getString(R.string.share)))
        }
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(top = 64.dp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_recovery_seed_news),
            contentDescription = "",
            colorFilter = ColorFilter.tint(MaterialTheme.appColors.onboardingHeadlineColor),
            modifier = Modifier.size(68.dp)
        )

        Spacer(modifier = Modifier.height(28.dp))

        Text(
            text = stringResource(id = R.string.copy_your_recovery_seed),
            color = MaterialTheme.appColors.seedInfoTextColor,
            fontFamily = RobotoMono,
            fontWeight = FontWeight.Medium,
            fontSize = 16.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().align(Alignment.CenterHorizontally)
        )

        Spacer(modifier = Modifier.height(40.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.appColors.dialogBackground)
                .border(1.dp, MaterialTheme.appColors.pinBoxInactiveBorder)
        ) {
            Text(
                text = seed,
                color = MaterialTheme.appColors.editTextColor,
                fontFamily = RobotoMono,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
                lineHeight = 21.sp,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 20.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            PrimaryButton(
                onClick = copyToClipBoard,
                shape = notchedCornerShape(BChatDimens.NotchMedium),
                containerColor = MaterialTheme.appColors.selectedItemBackground,
                contentColor = MaterialTheme.appColors.editTextColor,
                border = BorderStroke(1.dp, MaterialTheme.appColors.optionBorder),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
            ) {
                Text(
                    text = stringResource(id = R.string.copy_seed),
                    fontFamily = OpenSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )

                Spacer(modifier = Modifier.width(6.dp))

                Icon(
                    painter = painterResource(id = R.drawable.ic_copy),
                    contentDescription = "",
                    tint = MaterialTheme.appColors.userDetailsConfirmBackground,
                    modifier = Modifier
                        .size(12.dp)
                )
            }

            PrimaryButton(
                onClick = saveSeed,
                shape = notchedCornerShape(BChatDimens.NotchMedium),
                containerColor = MaterialTheme.appColors.dialogPositiveButtonBackground,
                contentColor = MaterialTheme.appColors.dialogPositiveButtonText,
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
            ) {
                Text(
                    text = stringResource(id = R.string.save),
                    fontFamily = OpenSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
            }
        }
    }
}

@Composable
private fun RecoveryWarningView(
    verifyPin: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
    ) {
        OutlinedCard(
            shape = RectangleShape,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.appColors.dialogBackground
            ),
            border = BorderStroke(1.dp, MaterialTheme.appColors.pinBoxInactiveBorder),
            modifier = Modifier
                .fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        horizontal = 16.dp,
                        vertical = 24.dp
                    )
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(78.dp)
                        .background(colorResource(id = R.color.important_icon_background), CircleShape)
                        .border(2.dp, colorResource(id = R.color.important_icon_outline), CircleShape)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_important),
                        contentDescription = "",
                        modifier = Modifier.size(46.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(id = R.string.important),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight(700),
                        fontSize = 16.sp,
                        color = MaterialTheme.appColors.secondaryContentColor
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = stringResource(id = R.string.never_share_your_seed_with_anyone),
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = MaterialTheme.appColors.editTextColor,
                        fontWeight = FontWeight(700),
                        fontSize = 16.sp
                    ),
                    textAlign = TextAlign.Center
                )

                Text(
                    text = stringResource(id = R.string.seed_permission_important_description),
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = MaterialTheme.appColors.restoreDescColor,
                        fontFamily = RobotoMono,
                        fontWeight = FontWeight.Light,
                        fontSize = 12.sp
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = stringResource(id = R.string.seed_permission_important_confirmTitle),
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = MaterialTheme.appColors.editTextColor,
                        fontWeight = FontWeight(600),
                        fontSize = 12.sp
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Design: a compact 182x52 button.
                PrimaryButton(
                    onClick = verifyPin,
                    shape = notchedCornerShape(10.dp),
                    containerColor = MaterialTheme.appColors.onboardingPrimaryButtonBackground,
                    contentColor = MaterialTheme.appColors.backgroundColor,
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier
                        .width(182.dp)
                        .height(52.dp)
                ) {
                    Text(
                        text = stringResource(id = R.string.seed_permission_important_confirmButton),
                        fontFamily = RobotoMono,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Preview
@Composable
fun RecoverySeedScreenPreview() {
    RecoverySeedScreen(
        seed = "Lorem ipsum dolor sit amet consectetur adipiscing elit Ut et massa mi. Aliquam in hendrerit urna. Pellentesque sit amet sapien fringilla, mattis ligula consectetur,.",
        markedAsSafe = true,
        verifyPin = {},
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    )
}
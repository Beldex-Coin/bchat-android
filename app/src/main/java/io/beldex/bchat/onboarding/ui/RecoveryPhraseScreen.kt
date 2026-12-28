package io.beldex.bchat.onboarding.ui

import android.content.res.Configuration
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.beldex.bchat.R
import io.beldex.bchat.compose_utils.BChatTheme
import io.beldex.bchat.compose_utils.OpenSans
import io.beldex.bchat.compose_utils.PrimaryButton
import io.beldex.bchat.compose_utils.RobotoMono
import io.beldex.bchat.compose_utils.appColors
import io.beldex.bchat.compose_utils.bchatBackground
import io.beldex.bchat.compose_utils.notchedCornerShape
import androidx.compose.ui.text.style.TextAlign
import io.beldex.bchat.compose_utils.BChatDimens
import io.beldex.bchat.compose_utils.scrollInLandscape

/**
 * Live seed-backup onboarding step (Figma `seed` 7546:982), hosted by
 * [io.beldex.bchat.onboarding.RecoveryPhraseActivity].
 */
@Composable
fun RecoveryPhraseScreen(
    title: String,
    seed: String,
    seedCopied: Boolean,
    onCopySeedClick: () -> Unit,
    onSaveClick: () -> Unit,
    onContinueClick: () -> Unit,
    onBackClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .bchatBackground(MaterialTheme.appColors.backgroundColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            OnboardingTopBar(title = title, onBackClick = onBackClick)

            val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
            Column(modifier = Modifier.weight(1f).scrollInLandscape()) {
                Column(
                    modifier = Modifier
                        // A weight inside a scrolling column would get no height, so only portrait uses it.
                        .then(if (isLandscape) Modifier else Modifier.weight(1f))
                        .padding(horizontal = 22.dp)
                ) {
                    // Figma: the free space sits above the icon (group starts ~170dp under the header).
                    Spacer(modifier = Modifier.weight(1f))
                    Icon(
                        painter = painterResource(id = R.drawable.ic_recovery_seed_news),
                        contentDescription = null,
                        tint = MaterialTheme.appColors.onboardingHeadlineColor,
                        modifier = Modifier
                            .size(68.dp)
                            .align(Alignment.CenterHorizontally)
                    )

                    Text(
                        text = stringResource(R.string.copy_your_recovery_seed),
                        color = MaterialTheme.appColors.seedInfoTextColor,
                        fontFamily = RobotoMono,
                        fontWeight = FontWeight.Normal,
                        fontSize = 18.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp)
                    )

                    Text(
                        text = seed,
                        color = MaterialTheme.appColors.editTextColor,
                        fontFamily = RobotoMono,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 20.dp)
                            .background(MaterialTheme.appColors.dialogBackground)
                            .border(1.dp, MaterialTheme.appColors.userDetailsCancelBackground)
                            .padding(19.dp)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PrimaryButton(
                            onClick = onCopySeedClick,
                            shape = notchedCornerShape(BChatDimens.NotchMedium),
                            containerColor = MaterialTheme.appColors.dialogBackground,
                            contentColor = MaterialTheme.appColors.editTextColor,
                            border = BorderStroke(1.dp, MaterialTheme.appColors.onboardingSecondaryButtonBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.copy_seed),
                                fontFamily = RobotoMono,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                            Icon(
                                painter = painterResource(id = R.drawable.ic_copy_seed),
                                contentDescription = null,
                                tint = MaterialTheme.appColors.primaryButtonColor,
                                modifier = Modifier
                                    .padding(start = 6.dp)
                                    .size(12.dp)
                            )
                        }

                        PrimaryButton(
                            onClick = onSaveClick,
                            shape = notchedCornerShape(BChatDimens.NotchMedium),
                            containerColor = MaterialTheme.appColors.onboardingPrimaryButtonBackground,
                            contentColor = MaterialTheme.appColors.backgroundColor,
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.save),
                                fontFamily = RobotoMono,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.weight(0.9f))
                }

                Text(
                    text = stringResource(R.string.copy_and_save_the_seed_to_continue),
                    color = MaterialTheme.appColors.onboardingCaptionColor,
                    fontFamily = OpenSans,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (!seedCopied) 1f else 0f)
                        .padding(horizontal = 22.dp, vertical = 8.dp)
                )

                OnboardingPrimaryButton(
                    text = stringResource(R.string.continue_2),
                    enabled = seedCopied,
                    onClick = onContinueClick,
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 16.dp)
                )
            }
        }
    }
}

@Preview
@Composable
private fun RecoveryPhraseScreenPreview() {
    BChatTheme {
        RecoveryPhraseScreen(
            title = "Recovery Phrase",
            seed = "abandon ability able about above absent absorb abstract absurd abuse access accident",
            seedCopied = false,
            onCopySeedClick = {},
            onSaveClick = {},
            onContinueClick = {},
            onBackClick = {}
        )
    }
}

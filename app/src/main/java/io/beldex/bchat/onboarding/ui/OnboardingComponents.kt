package io.beldex.bchat.onboarding.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.AnnotatedString
import io.beldex.bchat.R
import io.beldex.bchat.compose_utils.DialogContainer
import io.beldex.bchat.compose_utils.OpenSans
import io.beldex.bchat.compose_utils.PrimaryButton
import io.beldex.bchat.compose_utils.appColors
import io.beldex.bchat.compose_utils.notchedCornerShape
import io.beldex.bchat.compose_utils.BChatDimens

/**
 * Shared Revamp_2026 onboarding top bar: a back arrow + step title, matching the header row
 * seen across the onboarding frames (e.g. `display_name` 7546:1015/1036).
 */
@Composable
fun OnboardingTopBar(
    title: String,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {}
) {
    OnboardingTopBar(AnnotatedString(title), onBackClick, modifier, actions)
}

/** Same top bar, keeping span colours in the title (e.g. the grey "(1 Hop)" after "Hops"). */
@Composable
fun OnboardingTopBar(
    title: AnnotatedString,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val lineColor = MaterialTheme.appColors.callTopBarBorder
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .background(MaterialTheme.appColors.messageRequestItemBackground)
            .drawBehind {
                val line = 1.dp.toPx()
                drawRect(lineColor, Offset.Zero, Size(size.width, line))
                drawRect(lineColor, Offset(0f, size.height - line), Size(size.width, line))
            }
            .padding(end = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .fillMaxHeight()
                .clickable(onClick = onBackClick)
                .padding(start = 12.dp, end = 10.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_back_arrow),
                contentDescription = null,
                tint = MaterialTheme.appColors.editTextColor,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = title,
            color = MaterialTheme.appColors.editTextColor,
            fontFamily = OpenSans,
            fontWeight = FontWeight.Normal,
            fontSize = 16.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        actions()
    }
}

/**
 * Shared Revamp_2026 notched primary CTA button with a disabled state, matching the bottom-
 * pinned "Continue"/"Create Account" buttons seen across the onboarding frames.
 */
@Composable
fun OnboardingPrimaryButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    PrimaryButton(
        onClick = onClick,
        enabled = enabled,
        shape = notchedCornerShape(BChatDimens.NotchLarge),
        containerColor = MaterialTheme.appColors.onboardingPrimaryButtonBackground,
        contentColor = MaterialTheme.appColors.backgroundColor,
        disabledContainerColor = MaterialTheme.appColors.onboardingPrimaryButtonDisabledBackground,
        disabledContentColor = MaterialTheme.appColors.onboardingPrimaryButtonDisabledText,
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
    ) {
        Text(text = text, fontFamily = OpenSans, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
    }
}

/**
 * Themed replacement for the old [android.app.ProgressDialog]-based blocking spinner
 * (`BaseComponentActivity.showProgressDialog`) shown while the onboarding wallet/account is
 * being created, after display-name entry, on both the create- and restore-account flows. No
 * dedicated Figma frame covers this transient state, so it follows the same spinner+message
 * pattern already used elsewhere in the app (e.g. `ClearDataDialog`'s deleting step) rather than
 * inventing a new look. Non-dismissible, matching the old dialog's `setCancelable(false)`.
 */
@Composable
fun OnboardingLoadingOverlay(message: String) {
    DialogContainer(
        dismissOnBackPress = false,
        dismissOnClickOutside = false,
        onDismissRequest = {},
        wrapContentWidth = true
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            CircularProgressIndicator(color = MaterialTheme.appColors.primaryButtonColor)

            Text(
                text = message,
                color = MaterialTheme.appColors.editTextColor,
                fontFamily = OpenSans,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 16.dp)
            )
        }
    }
}

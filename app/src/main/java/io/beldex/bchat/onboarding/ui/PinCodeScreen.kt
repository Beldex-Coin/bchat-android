package io.beldex.bchat.onboarding.ui

import android.annotation.SuppressLint
import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.border
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backspace
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.beldex.bchat.compose_utils.BChatTheme
import io.beldex.bchat.compose_utils.BChatTypography
import io.beldex.bchat.compose_utils.OpenSans
import io.beldex.bchat.compose_utils.PinCodeView
import io.beldex.bchat.compose_utils.PrimaryButton
import io.beldex.bchat.compose_utils.RobotoMono
import io.beldex.bchat.compose_utils.appColors
import io.beldex.bchat.compose_utils.bchatBackground
import io.beldex.bchat.compose_utils.notchedCornerShape
import io.beldex.bchat.util.UiMode
import io.beldex.bchat.util.UiModeUtilities
import io.beldex.bchat.R
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.CardColors
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.unit.Dp
import io.beldex.bchat.compose_utils.BChatDimens

const val EXTRA_PIN_CODE_ACTION = "action"

data class PinCodeState(
    val step:PinCodeSteps = PinCodeSteps.OldPin,
    val stepTitle: String = "",
    val pin: String = "",
    val newPin: String = "",
    val reEnteredPin: String = "",
    val pinLength: Int = 4,
    val errorText: String? = null
)

enum class PinCodeAction(val action: Int) {
    ChangePinCode(1),
    VerifyPinCode(2),
    CreatePinCode(3),
    VerifyWalletPin(4),
    CreateWalletPin(5),
    ChangeWalletPin(6)
}

sealed interface PinCodeEvents {
    data object Submit: PinCodeEvents
    data class PinCodeChanged(val pinCode: String): PinCodeEvents
    data object ResetPinCode: PinCodeEvents
    data object EnableSixDigitPin : PinCodeEvents
    data object EnableFourDigitPin : PinCodeEvents
}

@Composable
fun PinCodeScreen(
    state: PinCodeState,
    onEvent: (PinCodeEvents) -> Unit
) {
    val isDarkTheme = UiModeUtilities.getUserSelectedUiMode(LocalContext.current) == UiMode.NIGHT
    val pin by remember(state) {
        mutableStateOf(
            value = when (state.step) {
                PinCodeSteps.EnterPin -> {
                    state.newPin
                }
                PinCodeSteps.OldPin,
                PinCodeSteps.VerifyPin -> {
                    state.pin
                }
                PinCodeSteps.ReEnterPin -> {
                    state.reEnteredPin
                }
            }
        )
    }

    val configuration = LocalConfiguration.current

    val isLandscape =
        configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    val isTablet =
        configuration.smallestScreenWidthDp >= 600

    when {
        isTablet && isLandscape -> {
            LandscapePinCodeScreen(
                state,
                pin,
                onEvent,
                isDarkTheme,
                isTablet = true
            )
        }

        isTablet -> {
            PortraitPinCodeScreen(
                state,
                pin,
                onEvent,
                isDarkTheme,
                isTablet = true
            )
        }

        isLandscape -> {
            LandscapePinCodeScreen(
                state,
                pin,
                onEvent,
                isDarkTheme,
                isTablet = false
            )
        }

        else -> {
            PortraitPinCodeScreen(
                state,
                pin,
                onEvent,
                isDarkTheme,
                isTablet = false
            )
        }
    }


}

@Composable
private fun PortraitPinCodeScreen(
    state: PinCodeState,
    pin: String,
    onEvent: (PinCodeEvents) -> Unit,
    isDarkTheme: Boolean,
    isTablet: Boolean
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    // Figma: the lock sits 61dp under the header and any extra height goes between the keypad and Next.
    // Height the rest of the screen needs (lock, PIN boxes, caption, digit switch, keypad, Next), so the
    // gap above the lock only shrinks when the screen is too short for it.
    val contentHeight = when {
        state.step == PinCodeSteps.VerifyPin -> if (isTablet) 700.dp else 560.dp
        else -> if (isTablet) 850.dp else 706.dp
    }
    val topGap = (maxHeight - contentHeight).coerceIn(16.dp, 61.dp)
    val compact = maxHeight < contentHeight + 16.dp
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .then(if (compact) Modifier.verticalScroll(rememberScrollState()) else Modifier)
    ) {
        Spacer(modifier = Modifier.height(topGap))
        Image(
            painter = painterResource(id = R.drawable.ic_pin_lock),
            colorFilter = if (state.errorText != null) ColorFilter.tint(MaterialTheme.appColors.negativeRedButtonBorder) else null,
            contentDescription = "",
            modifier = Modifier
                .height(if (isTablet) 140.dp else 66.dp)
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .padding(top = 32.dp, bottom = 8.dp)
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(0.8f)
                ) {
                PinCodeView(
                    pin = pin,
                    pinLength = state.pinLength,
                    isError = state.errorText != null,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = (state.errorText ?: state.stepTitle).uppercase(),
                color = MaterialTheme.appColors.onboardingCaptionColor,
                fontFamily = RobotoMono,
                fontSize = 13.5.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(0.8f)
            )

            if (state.step == PinCodeSteps.EnterPin) {
                Spacer(modifier = Modifier.height(16.dp))

                PrimaryButton(
                    onClick = {
                        if (state.pinLength == 4) {
                            onEvent(PinCodeEvents.EnableSixDigitPin)
                        } else {
                            onEvent(PinCodeEvents.EnableFourDigitPin)
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(200.dp)
                        .height(41.dp),
                    shape = notchedCornerShape(BChatDimens.NotchSmall),
                    containerColor = MaterialTheme.appColors.dialogBackground,
                    contentColor = MaterialTheme.appColors.editTextColor,
                    contentPadding = PaddingValues(0.dp),
                    border = BorderStroke(
                        width = 1.dp,
                        color = MaterialTheme.appColors.optionBorder
                    )
                ) {
                    Text(
                        text = stringResource(if (state.pinLength == 4) R.string.six_digit_pin else R.string.four_digit_pin),
                        fontFamily = RobotoMono,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        painterResource(id = R.drawable.ic_arrow_pin),
                        tint = MaterialTheme.appColors.editTextColor,
                        contentDescription = "PIN digit change",
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(if(state.step == PinCodeSteps.EnterPin) 8.dp else 10.dp))

        val cellHeight = if (isTablet) 88.dp else 60.dp
        val gridVerticalSpacing = if (isTablet) 14.dp else 29.dp
        PinKeypadGrid(
            state = state,
            pin = pin,
            onEvent = onEvent,
            cellHeight = cellHeight,
            verticalSpacing = gridVerticalSpacing,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 48.dp)
        )

        if (!compact) Spacer(modifier = Modifier.weight(1f)) else Spacer(modifier = Modifier.height(20.dp))

        if (state.step != PinCodeSteps.VerifyPin) {
            PrimaryButton(
                onClick = {
                    onEvent(PinCodeEvents.Submit)
                },
                enabled = pin.length == state.pinLength &&
                    // Re-enter step: Next only unlocks once the PIN actually matches the one entered before.
                    (state.step != PinCodeSteps.ReEnterPin || state.reEnteredPin == state.newPin) &&
                    state.errorText == null,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                shape = notchedCornerShape(BChatDimens.NotchMedium),
                containerColor = MaterialTheme.appColors.onboardingPrimaryButtonBackground,
                disabledContainerColor = MaterialTheme.appColors.onboardingPrimaryButtonDisabledBackground
            ) {
                Text(
                    text = stringResource(id = R.string.next),
                    style = BChatTypography.titleMedium.copy(
                        fontWeight = FontWeight.Normal,
                        color = if(pin.length == state.pinLength) MaterialTheme.appColors.backgroundColor else MaterialTheme.appColors.onboardingPrimaryButtonDisabledText
                    ),
                    modifier = Modifier
                        .padding(8.dp)
                )
            }
        }
    }
    }
}

@Composable
private fun PinKeypadGrid(
    state: PinCodeState,
    pin: String,
    onEvent: (PinCodeEvents) -> Unit,
    cellHeight: Dp,
    verticalSpacing: Dp,
    modifier: Modifier = Modifier
) {
    val keyColors = CardDefaults.cardColors(containerColor = MaterialTheme.appColors.onboardingKeypadKeyBackground)
    Column(
        verticalArrangement = Arrangement.spacedBy(verticalSpacing),
        modifier = modifier
    ) {
        listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("", "0", "<")).forEach { row ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                row.forEach { key ->
                    if (key.isEmpty()) {
                        Spacer(modifier = Modifier.weight(1f).height(cellHeight))
                    } else {
                        PinKeyCard(
                            colors = keyColors,
                            modifier = Modifier
                                .weight(1f)
                                .height(cellHeight)
                                .clickable {
                                    if (key == "<") {
                                        if (pin.isNotEmpty()) onEvent(PinCodeEvents.PinCodeChanged(pin.substring(0, pin.length - 1)))
                                    } else if (pin.length < state.pinLength) {
                                        onEvent(PinCodeEvents.PinCodeChanged(pin + key))
                                    }
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                if (key == "<") {
                                    Icon(
                                        Icons.Outlined.Backspace,
                                        contentDescription = "",
                                        tint = MaterialTheme.appColors.onboardingHeadlineColor
                                    )
                                } else {
                                    Text(
                                        text = key,
                                        fontFamily = RobotoMono,
                                        fontSize = 26.sp,
                                        color = MaterialTheme.appColors.editTextColor
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LandscapePinCodeScreen(
    state: PinCodeState,
    pin: String,
    onEvent: (PinCodeEvents) -> Unit,
    isDarkTheme: Boolean,
    isTablet: Boolean
) {

    Row(
        modifier = Modifier
            .fillMaxSize()
            .bchatBackground(MaterialTheme.appColors.backgroundColor)
    ) {
        val density = LocalDensity.current
        var buttonSize by remember {
            mutableStateOf(IntSize.Zero)
        }
        val buttonHeight = with(density) {
            buttonSize.height.toDp()
        }

        // LEFT SIDE
        Column(
            modifier = Modifier
                .weight(
                    if (isTablet) 0.40f else 0.40f
                )
                .fillMaxHeight()
                .padding(if (isTablet) 24.dp else 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {

            Image(
                painter = painterResource(
                    if (isDarkTheme)
                        R.drawable.ic_password_dark
                    else
                        R.drawable.ic_password_light
                ),
                contentDescription = null,
                modifier = Modifier.height(
                    if (isTablet) 150.dp else 80.dp
                )
            )

            Spacer(Modifier.height(20.dp))

            Box(
                modifier = Modifier.fillMaxWidth()
            ) {
                PinCodeView(
                    pin = pin,
                    pinLength = state.pinLength,
                    isError = state.errorText != null,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.height(12.dp))

            Text(text = state.errorText ?: state.stepTitle,
                color = MaterialTheme.appColors.onboardingCaptionColor,
                fontFamily = OpenSans,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
                style =
                    if (isTablet)
                        MaterialTheme.typography.headlineSmall
                    else
                        MaterialTheme.typography.titleMedium
            )

            if (state.step == PinCodeSteps.EnterPin) {

                Spacer(Modifier.height(16.dp))

                PrimaryButton(
                    onClick = {
                        if (state.pinLength == 4) {
                            onEvent(PinCodeEvents.EnableSixDigitPin)
                        } else {
                            onEvent(PinCodeEvents.EnableFourDigitPin)
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .height(41.dp),
                    shape = notchedCornerShape(BChatDimens.NotchSmall),
                    containerColor = MaterialTheme.appColors.dialogBackground,
                    contentColor = MaterialTheme.appColors.editTextColor,
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    border = BorderStroke(
                        width = 1.dp,
                        color = MaterialTheme.appColors.optionBorder
                    )
                ) {
                    Text(
                        text = stringResource(if (state.pinLength == 4) R.string.six_digit_pin else R.string.four_digit_pin),
                        fontFamily = RobotoMono,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        painterResource(id = R.drawable.ic_arrow_pin),
                        tint = MaterialTheme.appColors.editTextColor,
                        contentDescription = "PIN digit change",
                    )
                }
            }
        }

        // RIGHT SIDE
        Column(
            modifier = Modifier
                .weight(
                    if (isTablet) 0.60f else 0.60f
                )
                .fillMaxHeight()
        ) {


            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                val cellHeight =
                    if (isTablet) 84.dp else 48.dp
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            color = MaterialTheme.appColors.backgroundColor,
                            shape = RoundedCornerShape(
                                topStart = 16.dp,
                                topEnd = 16.dp
                            )
                        )
                ) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(
                                horizontal = if (isTablet) 48.dp else 12.dp,
                                vertical = 8.dp
                            )
                    ) {
                        repeat(12) {
                            when (val index = it + 1) {
                                10 -> {
                                    item {
                                        PinKeyCard(
                                            colors = CardDefaults.cardColors(
                                                containerColor = MaterialTheme.appColors.onboardingKeypadKeyBackground
                                            )
                                        ) {

                                        }
                                    }
                                }
                                11 -> {
                                    item {
                                        PinKeyCard(
                                            colors = CardDefaults.cardColors(
                                                containerColor = MaterialTheme.appColors.onboardingKeypadKeyBackground
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(cellHeight)
                                                .clickable {
                                                    if (pin.length < state.pinLength)
                                                        onEvent(PinCodeEvents.PinCodeChanged(pin + "0"))
                                                }
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                            ) {
                                                Text(
                                                    text = "0",
                                                    fontFamily = RobotoMono,
                                                    fontSize = 26.sp,
                                                    color = MaterialTheme.appColors.editTextColor
                                                )
                                            }
                                        }
                                    }
                                }
                                12 -> {
                                    item {
                                        PinKeyCard(
                                            colors = CardDefaults.cardColors(
                                                containerColor = MaterialTheme.appColors.onboardingKeypadKeyBackground
                                            ),
                                            modifier = Modifier
                                                .height(cellHeight)
                                                .clickable {
                                                    if (pin.isNotEmpty()) {
                                                        onEvent(
                                                            PinCodeEvents.PinCodeChanged(
                                                                pin.substring(
                                                                    0,
                                                                    pin.length - 1
                                                                )
                                                            )
                                                        )
                                                    }
                                                }
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                            ) {
                                                Icon(
                                                    Icons.Outlined.Backspace,
                                                    contentDescription = "",
                                                    tint = MaterialTheme.appColors.onboardingHeadlineColor
                                                )
                                            }
                                        }
                                    }
                                }
                                else -> {
                                    item {
                                        PinKeyCard(
                                            colors = CardDefaults.cardColors(
                                                containerColor = MaterialTheme.appColors.onboardingKeypadKeyBackground
                                            ),
                                            modifier = Modifier
                                                .height(cellHeight)
                                                .clickable {
                                                    if (pin.length < state.pinLength)
                                                        onEvent(PinCodeEvents.PinCodeChanged(pin + "$index"))
                                                }
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                            ) {
                                                Text(
                                                    text = "$index",
                                                    fontFamily = RobotoMono,
                                                    fontSize = 26.sp,
                                                    color = MaterialTheme.appColors.editTextColor
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (state.step != PinCodeSteps.VerifyPin) {
                        PrimaryButton(
                            onClick = {
                                onEvent(PinCodeEvents.Submit)
                            },
                            enabled = pin.length == state.pinLength &&
                    // Re-enter step: Next only unlocks once the PIN actually matches the one entered before.
                    (state.step != PinCodeSteps.ReEnterPin || state.reEnteredPin == state.newPin) &&
                    state.errorText == null,
                            modifier = Modifier
                                .fillMaxWidth().
                                padding(
                                    start = 16.dp,
                                    end = 16.dp,
                                    bottom = 16.dp
                                )
                                .align(Alignment.CenterHorizontally)
                                .onSizeChanged {
                                    buttonSize = it
                                },
                            shape = notchedCornerShape(BChatDimens.NotchMedium),
                            containerColor = MaterialTheme.appColors.onboardingPrimaryButtonBackground,
                            disabledContainerColor = MaterialTheme.appColors.onboardingPrimaryButtonDisabledBackground
                        ) {
                            Text(
                                text = stringResource(id = R.string.next),
                                style = BChatTypography.titleMedium.copy(
                                    fontWeight = FontWeight.Normal,
                                    color = if(pin.length == state.pinLength) MaterialTheme.appColors.backgroundColor else MaterialTheme.appColors.onboardingPrimaryButtonDisabledText
                                ),
                                modifier = Modifier
                                    .padding(8.dp)
                            )
                        }
                    }

                }
            }
        }
    }
}

@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@Preview
@Composable
fun PinCodeScreenPreview() {
    BChatTheme {
        Scaffold {
            PinCodeScreen(
                state = PinCodeState(),
                onEvent = {}
            )
        }
    }
}

@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@Preview(
    widthDp = 412,
    heightDp = 732
)
@Composable
fun PinCodeScreenPreview2() {
    BChatTheme {
        Scaffold {
            PinCodeScreen(
                state = PinCodeState(),
                onEvent = {}
            )
        }
    }
}

// Revamp_2026 keypad key (Figma 7546:3797): 86x60, top-right and bottom-left corners cut.
// Dark theme edge is a glass rim (brighter at top-left and bottom-right); light theme is a plain #CCCCCC line.
@Composable
private fun PinKeyCard(
    colors: CardColors,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = notchedCornerShape(10.dp)
    val rim = MaterialTheme.appColors.onboardingKeypadKeyBorder
    val rimDim = MaterialTheme.appColors.onboardingKeypadKeyBorderDim
    val borderBrush = remember(rim, rimDim) {
        Brush.linearGradient(0f to rim, 0.35f to rimDim, 0.65f to rimDim, 1f to rim)
    }
    Column(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.appColors.onboardingKeypadKeyBackground, shape)
            .border(1.dp, borderBrush, shape),
        content = content
    )
}

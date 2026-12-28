package io.beldex.bchat.compose_utils

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.platform.LocalView
import androidx.compose.runtime.SideEffect
import android.os.Build
import android.view.ViewGroup
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.RenderEffect
import android.graphics.Shader
import android.view.View
import android.view.Window
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.toArgb
import io.beldex.bchat.util.UiModeUtilities
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import java.util.WeakHashMap
import androidx.compose.ui.platform.LocalDensity
import io.beldex.bchat.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString

@Composable
fun DialogContainer(
    dismissOnBackPress : Boolean = false,
    dismissOnClickOutside : Boolean = false,
    onDismissRequest: () -> Unit,
    containerColor: Color? = null,
    wrapContentWidth: Boolean = false,
    shape: Shape = RectangleShape,
    showBorder: Boolean = true,
    alignBottom: Boolean = false,
    horizontalInset: Dp? = null,
    content: @Composable () -> Unit
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = dismissOnBackPress,
            dismissOnClickOutside = dismissOnClickOutside
        )
    ) {
        DialogWindowFrame(
            dismissOnClickOutside = dismissOnClickOutside,
            onDismissRequest = onDismissRequest,
            alignBottom = alignBottom
        ) {
        val isLandscape = LocalScreenShape.current.isLandscape
        DialogPanel(
            modifier = Modifier
                .consumeTaps()
                .then(
                    if (alignBottom)
                        Modifier
                            .fillMaxWidth()
                            .padding(start = 13.dp, end = 13.dp, bottom = 13.dp)
                    else if (wrapContentWidth)
                        Modifier.wrapContentWidth().padding(horizontal = 16.dp)
                    else if (horizontalInset != null && !isLandscape)
                        Modifier.fillMaxWidth().padding(horizontal = horizontalInset)
                    else
                        Modifier.fillMaxWidth(if (isLandscape) 0.6f else 0.9f)
                )
                .heightIn(max = 560.dp)
                .widthIn(max = if (isLandscape) 440.dp else 400.dp),
            shape = shape,
            containerColor = containerColor,
            showBorder = showBorder,
            content = content
        )
        }
    }
}

@Composable
fun DialogWindowFrame(
    dismissOnClickOutside: Boolean,
    onDismissRequest: () -> Unit,
    alignBottom: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window
    val screen = rememberScreenShape()
    val blurPx = with(LocalDensity.current) { POPUP_BACKDROP_BLUR.toPx() }
    val context = LocalContext.current
    SideEffect {
        window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        window?.setDimAmount(0f)
        window?.decorView?.requestLayout()
    }
    DisposableEffect(context) {
        val screenContent = context.findActivity()?.findViewById<View>(android.R.id.content)
        screenContent?.let { PopupBackdropBlur.acquire(it, blurPx) }
        onDispose { screenContent?.let { PopupBackdropBlur.release(it) } }
    }
    val dismiss by rememberUpdatedState(onDismissRequest)
    CompositionLocalProvider(LocalScreenShape provides screen) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.appColors.dialogScrim)
                .then(
                    if (dismissOnClickOutside) Modifier.pointerInput(Unit) { detectTapGestures { dismiss() } }
                    else Modifier
                ),
            contentAlignment = if (alignBottom) Alignment.BottomCenter else Alignment.Center,
            content = content
        )
    }
}

private val POPUP_BACKDROP_BLUR = 20.dp

object PopupBackdropBlur {
    private val openCount = WeakHashMap<View, Int>()

    fun acquire(screenContent: View, radiusPx: Float) {
        val count = (openCount[screenContent] ?: 0) + 1
        openCount[screenContent] = count
        if (count == 1 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            screenContent.setRenderEffect(RenderEffect.createBlurEffect(radiusPx, radiusPx, Shader.TileMode.CLAMP))
        }
    }

    fun release(screenContent: View) {
        val count = (openCount[screenContent] ?: 1) - 1
        if (count > 0) {
            openCount[screenContent] = count
            return
        }
        openCount.remove(screenContent)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) screenContent.setRenderEffect(null)
    }
}

/**
 * The same Figma backdrop for popups that are not built with [DialogContainer] (DialogFragments such
 * as [io.beldex.bchat.conversation.v2.utilities.BaseDialog]): the screen behind is blurred and tinted
 * with the theme's popup scrim instead of the system's black dim. Call [show] in onStart and [hide] in
 * onStop.
 */
object PopupBackdrop {
    private val previousForeground = WeakHashMap<View, Drawable?>()

    fun show(activity: Activity, window: Window?) {
        window?.setDimAmount(0f)
        val screenContent = activity.findViewById<View>(android.R.id.content) ?: return
        if (previousForeground.containsKey(screenContent)) return
        previousForeground[screenContent] = screenContent.foreground
        val scrim = if (UiModeUtilities.isDayUiMode(activity)) lightColors.dialogScrim else darkColors.dialogScrim
        screenContent.foreground = ColorDrawable(scrim.toArgb())
        PopupBackdropBlur.acquire(screenContent, POPUP_BACKDROP_BLUR.value * activity.resources.displayMetrics.density)
    }

    fun hide(activity: Activity) {
        val screenContent = activity.findViewById<View>(android.R.id.content) ?: return
        if (!previousForeground.containsKey(screenContent)) return
        screenContent.foreground = previousForeground.remove(screenContent)
        PopupBackdropBlur.release(screenContent)
    }
}

private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

fun Modifier.consumeTaps(): Modifier = pointerInput(Unit) { detectTapGestures { } }

/**
 * Revamp_2026 popup panel: opaque radial gradient #1A1A1A -> #0B0B0B with a #444 hairline
 * (Figma "Frame 3011"). Content only, so it can sit inside a Compose [Dialog] or a DialogFragment.
 */
@Composable
fun DialogPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RectangleShape,
    containerColor: Color? = null,
    showBorder: Boolean = true,
    content: @Composable () -> Unit
) {
    val panelBrush = when {
        containerColor != null -> SolidColor(containerColor)
        else -> Brush.radialGradient(
            colors = listOf(MaterialTheme.appColors.dialogPanelGradientStart, MaterialTheme.appColors.dialogPanelGradientEnd),
            radius = 700f
        )
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(panelBrush, shape)
            .then(
                if (showBorder) Modifier.border(
                    1.dp,
                    MaterialTheme.appColors.optionBorder,
                    shape
                ) else Modifier
            )
    ) {
        content()
    }
}


// Revamp_2026 success popup (Figma 7546:22102): approval badge, title, compact OK button.
@Composable
fun SuccessPopup(
    title: String,
    onDismiss: () -> Unit,
    okEnabled: Boolean = true
) {
    DialogContainer(
        dismissOnBackPress = false,
        dismissOnClickOutside = false,
        onDismissRequest = onDismiss,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 28.dp, horizontal = 16.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_success_approval),
                contentDescription = null,
                modifier = Modifier.size(60.dp)
            )
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = title,
                textAlign = TextAlign.Center,
                color = MaterialTheme.appColors.editTextColor,
                fontFamily = OpenSans,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
            Spacer(modifier = Modifier.height(17.dp))
            PrimaryButton(
                onClick = onDismiss,
                enabled = okEnabled,
                shape = notchedCornerShape(io.beldex.bchat.compose_utils.BChatDimens.NotchMedium),
                containerColor = MaterialTheme.appColors.onboardingPrimaryButtonBackground,
                contentColor = MaterialTheme.appColors.backgroundColor,
                modifier = Modifier
                    .width(158.dp)
                    .height(52.dp)
            ) {
                Text(
                    text = stringResource(id = R.string.ok),
                    fontFamily = RobotoMono,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
            }
        }
    }
}

// Revamp_2026 dialog buttons (Figma 7546:5067): 162x52 notched, dark neutral "cancel" and a
// tinted "confirm" (red tint for destructive actions, green tint otherwise).
@Composable
fun DialogCancelButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fontFamily: FontFamily = OpenSans,
    textColor: Color = MaterialTheme.appColors.editTextColor,
    icon: Painter? = null,
    borderColor: Color = MaterialTheme.appColors.optionBorder,
    labelColor: Color = MaterialTheme.appColors.dialogNegativeButtonText
) {
    PrimaryButton(
        onClick = onClick,
        shape = notchedCornerShape(BChatDimens.NotchMedium),
        containerColor = MaterialTheme.appColors.selectedItemBackground,
        contentColor = textColor,
        border = BorderStroke(1.dp, borderColor),
        contentPadding =PaddingValues(0.dp),
        modifier = modifier.heightIn(min = BChatDimens.DialogButtonMinHeight)
    ) {
        if (icon != null) {
            androidx.compose.material3.Icon(painter = icon, contentDescription = null, tint = textColor, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(text = text, fontFamily = fontFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = labelColor)
    }
}

@Composable
fun DialogConfirmButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    destructive: Boolean = false,
    enabled: Boolean = true,
    textColor: Color? = null
) {
    val containerColor = if (destructive) MaterialTheme.appColors.negativeRedButtonBorder.copy(alpha = 0.1f)
    else MaterialTheme.appColors.dialogPositiveButtonBackground
    val labelColor = textColor ?: if (destructive) colorResource(R.color.disappear_icon_color)
    else MaterialTheme.appColors.dialogPositiveButtonText
    val containerBorder = if (destructive) MaterialTheme.appColors.negativeRedButtonBorder
    else MaterialTheme.appColors.dialogPositiveButtonBorder
    PrimaryButton(
        onClick = onClick,
        enabled = enabled,
        shape = notchedCornerShape(BChatDimens.NotchMedium),
        containerColor = containerColor,
        contentColor = MaterialTheme.appColors.editTextColor,
        border = BorderStroke(0.5.dp, containerBorder),
        contentPadding = PaddingValues(0.dp),
        modifier = modifier.heightIn(min = BChatDimens.DialogButtonMinHeight)
    ) {
        Text(text = text, fontFamily = OpenSans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = labelColor)
    }
}

/**
 * Revamp_2026 popup content (Figma "Voice/Video Calls", "Trust", "Permission Required"): an optional
 * notched icon tile left of the title + message, then a Cancel + confirm pair. Content only, so it can
 * be placed in [DialogContainer] or in a [DialogPanel] hosted by a DialogFragment.
 */
@Composable
fun PopupBody(
    title: String,
    message: AnnotatedString,
    confirmText: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    icon: Painter? = null,
    cancelText: String? = null,
    onCancel: () -> Unit = {},
    destructive: Boolean = false,
    middleText: String? = null,
    onMiddle: () -> Unit = {},
    /** When set, a square close tile is shown at the top right (Figma "Open URL?", "Delete message"). */
    onClose: (() -> Unit)? = null,
    middleIcon: Painter? = null,
    confirmIcon: Painter? = null,
    confirmContainerColor: Color = MaterialTheme.appColors.dialogPositiveButtonBackground,
    confirmContentColor: Color = MaterialTheme.appColors.dialogPositiveButtonText,
    confirmBorderColor: Color = MaterialTheme.appColors.dialogPositiveButtonBorder,
    destructiveTextColor: Color? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 15.dp, vertical = 18.dp)
    ) {
        Row {
            if (icon != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(58.dp)
                        .background(MaterialTheme.appColors.userDetailsCancelBackground, singleCornerCutShape(BChatDimens.NotchMedium, NotchCorner.TopRight))
                ) {
                    Icon(
                        painter = icon,
                        contentDescription = null,
                        tint = MaterialTheme.appColors.editTextColor,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        color = MaterialTheme.appColors.editTextColor,
                        fontFamily = OpenSans,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        modifier = Modifier.weight(1f)
                    )
                    if (onClose != null) CloseTile(onClose)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = message,
                    color = MaterialTheme.appColors.editTextColor,
                    fontFamily = RobotoMono,
                    fontSize = 13.sp,
                    lineHeight = 20.sp
                )
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (cancelText != null) {
                DialogCancelButton(
                    text = cancelText,
                    onClick = onCancel,
                    fontFamily = RobotoMono,
                    textColor = MaterialTheme.appColors.editTextColor,
                    modifier = Modifier.weight(1f)
                )
            }
            if (middleText != null) {
                DialogCancelButton(
                    text = middleText,
                    onClick = onMiddle,
                    fontFamily = RobotoMono,
                    textColor = MaterialTheme.appColors.editTextColor,
                    // Figma: the middle action (e.g. Copy) label is the main text colour, like its icon.
                    labelColor = MaterialTheme.appColors.editTextColor,
                    icon = middleIcon,
                    modifier = Modifier.weight(1f)
                )
            }
            if (destructive) {
                DialogConfirmButton(
                    text = confirmText,
                    onClick = onConfirm,
                    destructive = true,
                    textColor = destructiveTextColor,
                    modifier = Modifier.weight(1f)
                )
            } else {
                PrimaryButton(
                    onClick = onConfirm,
                    shape = notchedCornerShape(BChatDimens.NotchMedium),
                    containerColor = confirmContainerColor,
                    contentColor = confirmContentColor,
                    border = BorderStroke(1.dp, confirmBorderColor),
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.weight(1f).heightIn(min = BChatDimens.DialogButtonMinHeight)
                ) {
                    if (confirmIcon != null) {
                        androidx.compose.material3.Icon(painter = confirmIcon, contentDescription = null, tint = confirmContentColor, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = confirmText,
                        fontFamily = RobotoMono,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

/** Square #222 close tile with an X, used at the top right of popups. */
@Composable
fun CloseTile(onClick: () -> Unit, modifier: Modifier = Modifier, size: Dp = 22.dp) {
    Image(
        painter = painterResource(id = R.drawable.ic_reactions_close_tile),
        contentDescription = stringResource(id = R.string.close),
        modifier = modifier
            .size(size)
            .clickable(onClick = onClick)
    )
}

@Composable
fun IconConfirmDialog(
    icon: Painter?,
    title: String,
    message: AnnotatedString,
    cancelText: String?,
    confirmText: String,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    dismissOnOutside: Boolean = true,
    destructive: Boolean = false,
    alignBottom: Boolean = false,
    destructiveTextColor: Color? = null
) {
    DialogContainer(
        dismissOnBackPress = true,
        dismissOnClickOutside = dismissOnOutside,
        onDismissRequest = onCancel,
        alignBottom = alignBottom
    ) {
        PopupBody(
            title = title,
            message = message,
            confirmText = confirmText,
            onConfirm = onConfirm,
            icon = icon,
            cancelText = cancelText,
            onCancel = onCancel,
            destructive = destructive,
            destructiveTextColor = destructiveTextColor
        )
    }
}

/** Message text with [bold] runs (e.g. a contact name) emphasised. */
fun boldedMessage(text: String, vararg bold: String): AnnotatedString =
    buildAnnotatedString {
        append(text)
        bold.forEach { part ->
            val start = text.indexOf(part)
            if (part.isNotEmpty() && start >= 0) {
                addStyle(SpanStyle(fontWeight = FontWeight.Bold), start, start + part.length)
            }
        }
    }


/** Light primary button used for the confirming action of a popup (Figma "Save", "OK", "Allow"). */
@Composable
fun DialogPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    PrimaryButton(
        onClick = onClick,
        enabled = enabled,
        shape = notchedCornerShape(BChatDimens.NotchMedium),
        containerColor = MaterialTheme.appColors.dialogPositiveButtonBackground,
        contentColor = MaterialTheme.appColors.dialogPositiveButtonText,
        disabledContainerColor = MaterialTheme.appColors.onboardingPrimaryButtonDisabledBackground,
        disabledContentColor = MaterialTheme.appColors.onboardingPrimaryButtonDisabledText,
        border = BorderStroke(1.dp, if (enabled) MaterialTheme.appColors.dialogPositiveButtonBorder else MaterialTheme.appColors.pinBoxInactiveBorder),
        contentPadding = PaddingValues(0.dp),
        modifier = modifier.heightIn(min = BChatDimens.DialogButtonMinHeight)
    ) {
        Text(text = text, fontFamily = RobotoMono, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

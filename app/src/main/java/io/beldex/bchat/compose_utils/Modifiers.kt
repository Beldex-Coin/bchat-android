package io.beldex.bchat.compose_utils

import android.content.res.Configuration
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.platform.LocalConfiguration

fun Modifier.noRippleCallback(onClick: () -> Unit) = composed {
    clickable(
        indication = null,
        interactionSource = remember {
            MutableInteractionSource()
        }
    ) {
        onClick()
    }
}

/**
 * Landscape leaves little height, so content that fits in portrait scrolls there instead of being
 * cut off. Weighted spacers inside collapse to nothing while scrolling, which is fine in landscape.
 */
@Composable
fun Modifier.scrollInLandscape(): Modifier {
    val scrollState = rememberScrollState()
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    return if (isLandscape) this.verticalScroll(scrollState) else this
}
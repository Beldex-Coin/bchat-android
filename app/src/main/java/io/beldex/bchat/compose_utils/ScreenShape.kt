package io.beldex.bchat.compose_utils

import android.content.ComponentCallbacks
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

data class ScreenShape(val isLandscape: Boolean, val widthDp: Int, val heightDp: Int)

private fun Configuration.toScreenShape() =
    ScreenShape(orientation == Configuration.ORIENTATION_LANDSCAPE, screenWidthDp, screenHeightDp)

@Composable
fun rememberScreenShape(): ScreenShape {
    val appContext = LocalContext.current.applicationContext
    var shape by remember { mutableStateOf(appContext.resources.configuration.toScreenShape()) }
    DisposableEffect(appContext) {
        val callbacks = object : ComponentCallbacks {
            override fun onConfigurationChanged(newConfig: Configuration) {
                shape = newConfig.toScreenShape()
            }

            @Deprecated("Deprecated in Java")
            override fun onLowMemory() = Unit
        }
        appContext.registerComponentCallbacks(callbacks)
        onDispose { appContext.unregisterComponentCallbacks(callbacks) }
    }
    return shape
}

val LocalScreenShape = staticCompositionLocalOf { ScreenShape(isLandscape = false, widthDp = 0, heightDp = 0) }

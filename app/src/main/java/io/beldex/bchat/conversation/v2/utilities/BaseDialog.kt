package io.beldex.bchat.conversation.v2.utilities

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.fragment.app.DialogFragment
import io.beldex.bchat.compose_utils.BChatTheme
import io.beldex.bchat.compose_utils.DialogPanel
import io.beldex.bchat.compose_utils.PopupBackdrop
import io.beldex.bchat.compose_utils.rememberScreenShape
import io.beldex.bchat.util.UiMode
import io.beldex.bchat.util.UiModeUtilities
import android.R
import android.view.LayoutInflater
import androidx.compose.foundation.layout.Box

/**
 * Base for the app's small dialogs. Renders [Content] in the shared Revamp_2026 popup panel, so
 * every subclass gets the same look as the Compose popups. Subclasses only implement [Content].
 */
open class BaseDialog : DialogFragment() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setStyle(STYLE_NO_TITLE, 0)
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.apply {
            setBackgroundDrawableResource(R.color.transparent)
            setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        // Figma popup backdrop (blurred, themed tint) instead of the system's black dim.
        activity?.let { PopupBackdrop.show(it, dialog?.window) }
    }

    override fun onStop() {
        activity?.let { PopupBackdrop.hide(it) }
        super.onStop()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = ComposeView(requireContext()).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        setContent {
            BChatTheme(darkTheme = UiModeUtilities.getUserSelectedUiMode(requireContext()) == UiMode.NIGHT) {
                val isLandscape = rememberScreenShape().isLandscape
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    DialogPanel(
                        modifier = if (isLandscape) Modifier.fillMaxWidth(0.6f).widthIn(max = 440.dp)
                        else Modifier.fillMaxWidth()
                    ) { this@BaseDialog.Content() }
                }
            }
        }
    }

    /** The popup body, e.g. a [io.beldex.bchat.compose_utils.PopupBody]. */
    @Composable
    open fun Content() {
    }
}

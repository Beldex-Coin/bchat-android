package io.beldex.bchat.conversation.v2

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context.CLIPBOARD_SERVICE
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.style.StyleSpan
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.coordinatorlayout.widget.CoordinatorLayout
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import io.beldex.bchat.R
import io.beldex.bchat.databinding.FragmentModalUrlBottomSheetBinding
import io.beldex.bchat.util.UiModeUtilities

class ModalUrlBottomSheet(private val url: String): BottomSheetDialogFragment(), View.OnClickListener {
    private lateinit var binding: FragmentModalUrlBottomSheetBinding
    
    override fun onCreateView(inflater: LayoutInflater,container: ViewGroup?,savedInstanceState: Bundle?): View {
        binding = FragmentModalUrlBottomSheetBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val explanation = resources.getString(R.string.dialog_open_url_explanation, url)
        val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        if (!isLandscape) {
            val layouts = view.layoutParams as ViewGroup.MarginLayoutParams
            layouts.leftMargin = 32
            layouts.rightMargin = 32
            layouts.bottomMargin = 24
            view.layoutParams = layouts
        }
        val spannable = SpannableStringBuilder(explanation)
        val startIndex = explanation.indexOf(url)
        spannable.setSpan(StyleSpan(Typeface.BOLD), startIndex, startIndex + url.count(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        binding.openURLExplanationTextView.text = spannable
        binding.cancelButton.setOnClickListener(this)
        binding.copyButton.setOnClickListener(this)
        binding.openURLButton.setOnClickListener(this)
    }

    private fun open() {
        try {
            val uri = Uri.parse(url)
            val intent = if (uri.isBChatDeepLink()) {
                Intent(requireContext(), ConversationActivityV2::class.java).apply {
                    action = Intent.ACTION_VIEW
                    data = uri
                }
            } else {
                Intent(Intent.ACTION_VIEW, uri)
            }
            requireContext().startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(context, R.string.invalid_url, Toast.LENGTH_SHORT).show()
        }
        dismiss()
    }

    private fun Uri.isBChatDeepLink(): Boolean {
        val host = host?.lowercase() ?: return false
        val room = path
            ?.trim('/')
            ?.takeIf { it.isNotBlank() && '/' !in it }
            ?.lowercase()

        return (host == "social.beldex.io" && !room.isNullOrBlank()) ||
            (host == "beldex.io" && path == "/chat")
    }

    private fun copy() {
        val clip = ClipData.newPlainText("URL", url)
        val manager = requireContext().getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        manager.setPrimaryClip(clip)
        Toast.makeText(requireContext(), R.string.copied_to_clipboard, Toast.LENGTH_SHORT).show()
        dismiss()
    }

    override fun onStart() {
        super.onStart()
        val window = dialog?.window ?: return
        val isLightMode = UiModeUtilities.isDayUiMode(requireContext())
        window.setDimAmount(if (isLightMode) 0.1f else 0.75f)

        val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val bottomSheet = dialog?.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
        if (bottomSheet != null && bottomSheet.parent is CoordinatorLayout) {
            val behavior = BottomSheetBehavior.from(bottomSheet)
            behavior.state = BottomSheetBehavior.STATE_EXPANDED
            behavior.isHideable = true
            behavior.skipCollapsed = true
            if (isLandscape) {
                val displayHeight = resources.displayMetrics.heightPixels
                behavior.maxHeight = (displayHeight * 0.9).toInt()
            }
        }
    }

    override fun onClick(v: View?) {
        when (v) {
            binding.openURLButton -> open()
            binding.copyButton -> copy()
            binding.cancelButton -> dismiss()
        }
    }
}

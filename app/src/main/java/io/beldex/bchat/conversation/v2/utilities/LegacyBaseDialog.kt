package io.beldex.bchat.conversation.v2.utilities

import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import io.beldex.bchat.compose_utils.PopupBackdrop

/** The pre-revamp AlertDialog-based base, kept for dialogs not converted to [BaseDialog] yet. */
open class LegacyBaseDialog : DialogFragment() {

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val builder = AlertDialog.Builder(requireContext())
        setContentView(builder)
        val result = builder.create()
        result.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        return result
    }

    override fun onStart() {
        super.onStart()
        activity?.let { PopupBackdrop.show(it, dialog?.window) }
    }

    override fun onStop() {
        activity?.let { PopupBackdrop.hide(it) }
        super.onStop()
    }

    open fun setContentView(builder: AlertDialog.Builder) {
        // To be overridden by subclasses
    }
}

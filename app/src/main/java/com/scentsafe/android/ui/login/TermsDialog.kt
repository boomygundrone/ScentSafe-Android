package com.scentsafe.android.ui.login

import android.app.Dialog
import android.os.Bundle
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.scentsafe.android.R

/**
 * Dialog shown when user taps "Continue as Guest" before accepting terms.
 */
class TermsDialog : androidx.fragment.app.DialogFragment() {

    var onAccept: (() -> Unit)? = null
    var onDecline: (() -> Unit)? = null

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        return MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.terms_title)
            .setMessage(R.string.i_agree_terms)
            .setPositiveButton(R.string.accept) { _, _ -> onAccept?.invoke() }
            .setNegativeButton(R.string.decline) { _, _ -> onDecline?.invoke() }
            .create()
    }

    companion object {
        const val TAG = "TermsDialog"
    }
}

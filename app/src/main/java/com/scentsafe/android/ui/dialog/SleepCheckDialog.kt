package com.scentsafe.android.ui.dialog

import android.app.Dialog
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentActivity
import com.scentsafe.android.R
import com.scentsafe.android.data.PreferencesManager
import com.scentsafe.android.model.SleepDuration

class SleepCheckDialog : DialogFragment() {

    var onConfirm: ((SleepDuration) -> Unit)? = null

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val options = SleepDuration.entries.map {
            if ((activity?.applicationContext?.let { ctx ->
                    PreferencesManager.getInstance(ctx).isZh
                } == true)) it.labelZh else it.label
        }.toTypedArray()

        return AlertDialog.Builder(requireContext())
            .setTitle(R.string.sleep_check_title)
            .setMessage(R.string.sleep_check_desc)
            .setItems(options) { _, which ->
                val selected = SleepDuration.entries[which]
                onConfirm?.invoke(selected)
                dismiss()
            }
            .setCancelable(false)
            .create()
    }

    companion object {
        fun show(
            activity: FragmentActivity,
            preferencesManager: PreferencesManager,
            onConfirm: (SleepDuration) -> Unit
        ) {
            val fragmentManager = activity.supportFragmentManager
            val dialog = SleepCheckDialog().apply {
                this.onConfirm = onConfirm
            }
            dialog.show(fragmentManager, "SleepCheckDialog")
        }
    }
}

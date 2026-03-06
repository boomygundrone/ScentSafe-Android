package com.scentsafe.android.ui.characters

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.DialogFragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.scentsafe.android.R
import com.scentsafe.android.model.AlertnessLevel
import com.scentsafe.android.model.CharacterType

class CharacterPickerDialog : DialogFragment() {

    var onCharacterSelected: ((CharacterType) -> Unit)? = null

    private var currentSelection: String = CharacterType.COFFEE_BUDDY.raw

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val view = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_character_picker, null)

        val gridLayout = view.findViewById<LinearLayout>(R.id.characterGrid)
        setupGrid(gridLayout)

        return MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.choose_buddy)
            .setView(view)
            .setNegativeButton(R.string.cancel, null)
            .create()
    }

    private fun setupGrid(container: LinearLayout) {
        val row1 = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        val row2 = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        CharacterType.entries.forEachIndexed { index, type ->
            val cell = createCharacterCell(type)
            if (index < 3) row1.addView(cell)
            else row2.addView(cell)
        }

        container.addView(row1)
        container.addView(row2)
    }

    private fun createCharacterCell(type: CharacterType): LinearLayout {
        val cell = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            gravity = android.view.Gravity.CENTER
            setPadding(16, 16, 16, 16)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val buddyView = BuddyView(requireContext()).apply {
            characterType = type
            alertnessLevel = AlertnessLevel.ENERGIZED
            score = 100
            layoutParams = LinearLayout.LayoutParams(160, 160)
        }

        val label = TextView(requireContext()).apply {
            text = type.displayName
            textSize = 12f
            gravity = android.view.Gravity.CENTER
            setTextColor(ContextCompat.getColor(context, R.color.on_surface_high))
        }

        cell.addView(buddyView)
        cell.addView(label)

        cell.setOnClickListener {
            onCharacterSelected?.invoke(type)
            dismiss()
        }

        return cell
    }

    companion object {
        const val TAG = "CharacterPickerDialog"
    }
}

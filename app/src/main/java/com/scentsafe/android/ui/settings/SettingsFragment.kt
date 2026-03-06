package com.scentsafe.android.ui.settings

import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.scentsafe.android.R
import com.scentsafe.android.databinding.FragmentSettingsBinding
import com.scentsafe.android.model.CharacterType
import com.scentsafe.android.ui.main.MainActivity
import kotlinx.coroutines.launch

class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    private val mainActivity: MainActivity
        get() = activity as MainActivity

    private val preferencesManager get() = mainActivity.preferencesManager
    private val bluetoothManager get() = mainActivity.bluetoothManager

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.versionText.text = getVersionName()

        setupThemeToggle()
        setupTextSizeToggle()
        setupShiftMode()
        setupBleRow()
        setupCalibrateRow()
        setupChooseBuddyRow()
        setupLanguageRow()
        setupSoundAlertsRow()
        setupFaqRow()
        observeBleStatus()
    }

    private fun getVersionName(): String {
        return try {
            val pInfo: PackageInfo =
                requireContext().packageManager.getPackageInfo(requireContext().packageName, 0)
            pInfo.versionName ?: "1.0.0"
        } catch (e: PackageManager.NameNotFoundException) {
            "1.0.0"
        }
    }

    private fun setupThemeToggle() {
        val isDark = preferencesManager.isDarkMode
        binding.themeToggle.check(if (isDark) R.id.darkThemeButton else R.id.lightThemeButton)

        binding.themeToggle.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            val newDark = checkedId == R.id.darkThemeButton
            if (preferencesManager.isDarkMode != newDark) {
                preferencesManager.isDarkMode = newDark
                mainActivity.recreateWithTheme()
            }
        }
    }

    private fun setupTextSizeToggle() {
        val size = preferencesManager.textSize
        val checkedId = when (size) {
            "small" -> R.id.textSmallButton
            "large" -> R.id.textLargeButton
            else -> R.id.textMediumButton
        }
        binding.textSizeToggle.check(checkedId)

        binding.textSizeToggle.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            val newSize = when (checkedId) {
                R.id.textSmallButton -> "small"
                R.id.textLargeButton -> "large"
                else -> "medium"
            }
            preferencesManager.textSize = newSize
        }
    }

    private fun setupShiftMode() {
        binding.shiftModeSwitch.isChecked = preferencesManager.useShiftMode
        binding.shiftModeSwitch.setOnCheckedChangeListener { _, checked ->
            preferencesManager.useShiftMode = checked
        }
    }

    private fun setupBleRow() {
        binding.bleDeviceRow.setOnClickListener {
            // TODO: Open BLE device picker
        }
    }

    private fun setupCalibrateRow() {
        binding.calibrateRow.setOnClickListener {
            // TODO: Navigate to calibration
            mainActivity.drowsinessDetectionManager.resetBaseline()
        }
    }

    private fun setupChooseBuddyRow() {
        val character = CharacterType.fromRaw(preferencesManager.selectedCharacter)
        binding.buddyNameText.text = if (preferencesManager.isZh) character.displayNameZh else character.displayName

        binding.chooseBuddyRow.setOnClickListener {
            showCharacterPicker()
        }
    }

    private fun showCharacterPicker() {
        val options = CharacterType.entries.map {
            if (preferencesManager.isZh) it.displayNameZh else it.displayName
        }.toTypedArray()

        AlertDialog.Builder(requireContext())
            .setTitle(R.string.choose_buddy)
            .setItems(options) { _, which ->
                val selected = CharacterType.entries[which]
                preferencesManager.selectedCharacter = selected.raw
                binding.buddyNameText.text =
                    if (preferencesManager.isZh) selected.displayNameZh else selected.displayName
            }
            .show()
    }

    private fun setupLanguageRow() {
        binding.languageValueText.text = if (preferencesManager.isZh) "繁體中文" else "English"

        binding.languageRow.setOnClickListener {
            showLanguageDialog()
        }
    }

    private fun showLanguageDialog() {
        val options = arrayOf("English", "繁體中文")
        val current = if (preferencesManager.isZh) 1 else 0

        AlertDialog.Builder(requireContext())
            .setTitle(R.string.select_language)
            .setSingleChoiceItems(options, current) { dialog, which ->
                preferencesManager.appLanguage = if (which == 1) "zh" else "en"
                binding.languageValueText.text = options[which]
                dialog.dismiss()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun setupSoundAlertsRow() {
        binding.soundAlertsRow.setOnClickListener {
            // TODO: Navigate to sound settings
        }
    }

    private fun setupFaqRow() {
        binding.faqRow.setOnClickListener {
            // TODO: Open FAQ
        }
    }

    private fun observeBleStatus() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                bluetoothManager.connectionStatus.observe(viewLifecycleOwner) { status ->
                    binding.bleStatusText.text = status
                }
                bluetoothManager.isConnected.observe(viewLifecycleOwner) { connected ->
                    binding.bleStatusText.setTextColor(
                        ContextCompat.getColor(
                            requireContext(),
                            if (connected) R.color.success else R.color.on_surface_medium
                        )
                    )
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

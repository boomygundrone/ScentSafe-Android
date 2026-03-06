package com.scentsafe.android.ui.login

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.scentsafe.android.R
import com.scentsafe.android.databinding.ActivityLoginBinding
import com.scentsafe.android.data.PreferencesManager
import com.scentsafe.android.ui.main.MainActivity
import com.scentsafe.android.ui.onboarding.OnboardingActivity
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class LoginActivity : AppCompatActivity() {

    @Inject
    lateinit var prefs: PreferencesManager

    private lateinit var binding: ActivityLoginBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyThemeFromPreferences()
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupLanguageChips()
        setupDarkModeToggle()
        setupContinueAsGuest()
    }

    private fun setupLanguageChips() {
        binding.chipZh.isChecked = prefs.appLanguage == "zh-TW"
        binding.chipEng.isChecked = prefs.appLanguage == "en"

        binding.chipZh.setOnClickListener {
            prefs.appLanguage = "zh-TW"
            binding.chipZh.isChecked = true
            binding.chipEng.isChecked = false
        }
        binding.chipEng.setOnClickListener {
            prefs.appLanguage = "en"
            binding.chipEng.isChecked = true
            binding.chipZh.isChecked = false
        }
    }

    private fun setupDarkModeToggle() {
        binding.darkModeToggle.setOnClickListener {
            prefs.isDarkMode = !prefs.isDarkMode
            applyThemeFromPreferences()
            recreate()
        }
    }

    private fun setupContinueAsGuest() {
        binding.continueAsGuestButton.setOnClickListener {
            if (prefs.hasAcceptedTerms) {
                proceedAfterTerms()
            } else {
                showTermsDialog()
            }
        }
    }

    private fun showTermsDialog() {
        val dialog = TermsDialog().apply {
            onAccept = {
                prefs.hasAcceptedTerms = true
                proceedAfterTerms()
            }
            onDecline = { /* Stay on login */ }
        }
        dialog.show(supportFragmentManager, TermsDialog.TAG)
    }

    private fun applyThemeFromPreferences() {
        AppCompatDelegate.setDefaultNightMode(
            if (prefs.isDarkMode) AppCompatDelegate.MODE_NIGHT_YES
            else AppCompatDelegate.MODE_NIGHT_NO
        )
    }

    private fun proceedAfterTerms() {
        when {
            prefs.hasCompletedOnboarding -> {
                startActivity(Intent(this, MainActivity::class.java))
                finish()
            }
            else -> {
                startActivity(Intent(this, OnboardingActivity::class.java))
                finish()
            }
        }
    }
}

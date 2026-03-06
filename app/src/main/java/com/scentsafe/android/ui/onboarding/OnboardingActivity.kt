package com.scentsafe.android.ui.onboarding

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.scentsafe.android.R
import com.scentsafe.android.databinding.ActivityOnboardingBinding
import com.scentsafe.android.data.PreferencesManager
import com.scentsafe.android.ui.main.MainActivity
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class OnboardingActivity : AppCompatActivity(), OnboardingCompleteFragment.Callback {

    @Inject
    lateinit var prefs: PreferencesManager

    private lateinit var binding: ActivityOnboardingBinding

    private var currentStep = 0
    private val fragments: List<() -> Fragment> = listOf(
        { CalibrateFragment() },
        { DeviceSetupFragment() },
        { GuidedCalibrationFragment() },
        { FeatureWalkthroughFragment() },
        { OnboardingCompleteFragment() }
    )

    private val dotViews by lazy {
        listOf(
            binding.dot1,
            binding.dot2,
            binding.dot3,
            binding.dot4,
            binding.dot5
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOnboardingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        showStep(0)
    }

    fun goNext() {
        if (currentStep < fragments.size - 1) {
            showStep(currentStep + 1)
        }
    }

    fun skip() {
        showStep(fragments.size - 1)
    }

    private fun showStep(step: Int) {
        currentStep = step
        updateDots()
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragments[step]())
            .commit()
    }

    private fun updateDots() {
        dotViews.forEachIndexed { index, view ->
            view.setBackgroundResource(
                if (index == currentStep) R.drawable.dot_indicator_active
                else R.drawable.dot_indicator_inactive
            )
        }
    }

    override fun onComplete() {
        prefs.hasCompletedOnboarding = true
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}

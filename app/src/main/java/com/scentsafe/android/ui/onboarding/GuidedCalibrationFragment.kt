package com.scentsafe.android.ui.onboarding

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.scentsafe.android.databinding.FragmentGuidedCalibrationBinding

class GuidedCalibrationFragment : Fragment() {

    private var _binding: FragmentGuidedCalibrationBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentGuidedCalibrationBinding.inflate(inflater, container, false)
        binding.nextButton.setOnClickListener {
            (activity as? OnboardingActivity)?.goNext()
        }
        return binding.root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

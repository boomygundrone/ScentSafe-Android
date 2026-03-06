package com.scentsafe.android.ui.alertness

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.scentsafe.android.R
import com.scentsafe.android.databinding.FragmentAlertnessDashboardBinding
import com.scentsafe.android.model.AlertnessLevel
import com.scentsafe.android.ui.main.MainActivity
import com.scentsafe.android.viewmodel.InsightsEngine
import kotlinx.coroutines.launch

class AlertnessDashboardFragment : Fragment() {

    private var _binding: FragmentAlertnessDashboardBinding? = null
    private val binding get() = _binding!!

    private val mainActivity: MainActivity
        get() = activity as MainActivity

    private val alertnessManager get() = mainActivity.alertnessScoreManager
    private val rideHistoryManager get() = mainActivity.rideHistoryManager

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAlertnessDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.restButton.setOnClickListener { alertnessManager.startResting() }
        binding.stopRestButton.setOnClickListener { alertnessManager.stopResting() }

        observeAlertness()
        observeRestState()
        observeRideHistory()
        observeInsights()
    }

    private fun observeAlertness() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                alertnessManager.score.observe(viewLifecycleOwner) { score ->
                    binding.scoreText.text = score.toString()
                }
                alertnessManager.alertnessLevel.observe(viewLifecycleOwner) { level ->
                    binding.alertnessLevelText.text = level.name.lowercase().replaceFirstChar { it.uppercase() }
                }
            }
        }
    }

    private fun observeRestState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                alertnessManager.isResting.observe(viewLifecycleOwner) { isResting ->
                    binding.restButton.visibility = if (isResting) View.GONE else View.VISIBLE
                    binding.restingLayout.visibility = if (isResting) View.VISIBLE else View.GONE
                }
                alertnessManager.restStartTime.observe(viewLifecycleOwner) { startTime ->
                    if (startTime != null) {
                        val mins = alertnessManager.restMinutesToFullRecharge
                        binding.restTimerText.text =
                            getString(R.string.min_to_full_recharge, mins)
                        val score = alertnessManager.score.value ?: 100
                        binding.restProgress.setProgressCompat(score, true)
                    }
                }
            }
        }
    }

    private fun observeRideHistory() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                rideHistoryManager.rideHistory.observe(viewLifecycleOwner) { _ ->
                    binding.behaviorPointsText.text =
                        rideHistoryManager.totalBehaviorPoints.value.toString()
                    binding.perfectRidesText.text =
                        rideHistoryManager.perfectRideCount.toString()
                }
                rideHistoryManager.totalBehaviorPoints.observe(viewLifecycleOwner) { points ->
                    binding.behaviorPointsText.text = points.toString()
                }
            }
        }
    }

    private fun observeInsights() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                rideHistoryManager.rideHistory.observe(viewLifecycleOwner) { rides ->
                    val insights = InsightsEngine.generateInsights(rides)
                    binding.insightsContainer.removeAllViews()
                    val prefs = mainActivity.preferencesManager
                    val isZh = prefs.isZh
                    for (insight in insights) {
                        val tv = TextView(requireContext()).apply {
                            text = if (isZh) insight.descriptionZh else insight.description
                            setPadding(0, 8, 0, 8)
                            setTextColor(
                                ContextCompat.getColor(context, R.color.on_surface_medium)
                            )
                            textSize = 14f
                        }
                        binding.insightsContainer.addView(tv)
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

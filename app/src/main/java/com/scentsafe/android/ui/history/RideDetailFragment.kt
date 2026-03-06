package com.scentsafe.android.ui.history

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.scentsafe.android.R
import com.scentsafe.android.databinding.FragmentRideDetailBinding
import com.scentsafe.android.ui.main.MainActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class RideDetailFragment : Fragment() {

    private var _binding: FragmentRideDetailBinding? = null
    private val binding get() = _binding!!

    private val mainActivity: MainActivity
        get() = activity as MainActivity

    private val rideHistoryManager get() = mainActivity.rideHistoryManager

    private val dateFormat = SimpleDateFormat("MMM d, yyyy 'at' HH:mm", Locale.getDefault())

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRideDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val rideId = arguments?.getString("rideId") ?: return
        val ride = rideHistoryManager.rideHistory.value?.find { it.id == rideId } ?: run {
            requireActivity().onBackPressedDispatcher.onBackPressed()
            return
        }

        binding.rideDateText.text = dateFormat.format(Date(ride.startTime))
        binding.rideDurationText.text = formatDuration(ride.duration)
        binding.startScoreText.text = ride.startScore.toString()
        binding.endScoreText.text = ride.endScore.toString()

        val delta = ride.endScore - ride.startScore
        binding.scoreDeltaText.text = when {
            delta > 0 -> "+$delta"
            delta < 0 -> delta.toString()
            else -> ""
        }
        binding.scoreDeltaText.setTextColor(
            ContextCompat.getColor(
                requireContext(),
                when {
                    delta > 0 -> R.color.success
                    delta < 0 -> R.color.danger
                    else -> R.color.on_surface_medium
                }
            )
        )

        binding.warningCountText.text = ride.warningCount.toString()
        binding.dangerCountText.text = ride.dangerCount.toString()
    }

    private fun formatDuration(seconds: Double): String {
        val mins = (seconds / 60).toInt()
        return if (mins >= 60) {
            val h = mins / 60
            val m = mins % 60
            "${h}h ${m}m"
        } else {
            "${mins} min"
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

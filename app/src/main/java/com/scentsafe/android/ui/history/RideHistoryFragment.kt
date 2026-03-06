package com.scentsafe.android.ui.history

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.scentsafe.android.R
import com.scentsafe.android.databinding.FragmentRideHistoryBinding
import com.scentsafe.android.model.RideSession
import com.scentsafe.android.ui.main.MainActivity
import kotlinx.coroutines.launch

class RideHistoryFragment : Fragment() {

    private var _binding: FragmentRideHistoryBinding? = null
    private val binding get() = _binding!!

    private val mainActivity: MainActivity
        get() = activity as MainActivity

    private val rideHistoryManager get() = mainActivity.rideHistoryManager

    private lateinit var rideAdapter: RideAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRideHistoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        rideAdapter = RideAdapter(
            onRideClick = { ride ->
                findNavController().navigate(
                    R.id.rideDetailFragment,
                    Bundle().apply { putString("rideId", ride.id) }
                )
            }
        )

        binding.ridesRecyclerView.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = rideAdapter
        }

        observeRides()
    }

    private fun observeRides() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                rideHistoryManager.rideHistory.observe(viewLifecycleOwner) { rides ->
                    rideAdapter.submitList(rides)
                    updateSummary(rides)
                    binding.emptyStateLayout.visibility =
                        if (rides.isEmpty()) View.VISIBLE else View.GONE
                    binding.ridesRecyclerView.visibility =
                        if (rides.isEmpty()) View.GONE else View.VISIBLE
                }
            }
        }
    }

    private fun updateSummary(rides: List<RideSession>) {
        binding.totalRidesText.text = rides.size.toString()
        binding.perfectRidesText.text = rideHistoryManager.perfectRideCount.toString()
        binding.avgScoreText.text = rideHistoryManager.averageScore.toString()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

package com.scentsafe.android.ui.history

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.scentsafe.android.R
import com.scentsafe.android.databinding.ItemRideBinding
import com.scentsafe.android.model.RideSession
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class RideAdapter(
    private val onRideClick: (RideSession) -> Unit
) : ListAdapter<RideSession, RideAdapter.RideViewHolder>(RideDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RideViewHolder {
        val binding = ItemRideBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return RideViewHolder(binding)
    }

    override fun onBindViewHolder(holder: RideViewHolder, position: Int) {
        holder.bind(getItem(position), onRideClick)
    }

    class RideViewHolder(private val binding: ItemRideBinding) : RecyclerView.ViewHolder(binding.root) {

        private val dateFormat = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())

        fun bind(ride: RideSession, onRideClick: (RideSession) -> Unit) {
            binding.root.setOnClickListener { onRideClick(ride) }

            val colorRes = when {
                ride.dangerCount > 0 -> R.color.danger
                ride.warningCount > 0 -> R.color.warning
                else -> R.color.success
            }
            binding.statusDot.setBackgroundColor(
                ContextCompat.getColor(binding.root.context, colorRes)
            )

            binding.dateText.text = dateFormat.format(Date(ride.startTime))
            binding.durationText.text = formatDuration(ride.duration)
            binding.perfectBadge.visibility = if (ride.isPerfectRide) View.VISIBLE else View.GONE
            binding.warningCountText.text = ride.warningCount.toString()
            binding.dangerCountText.text = ride.dangerCount.toString()

            val delta = ride.endScore - ride.startScore
            binding.scoreDeltaText.text = when {
                delta > 0 -> "+$delta"
                delta < 0 -> delta.toString()
                else -> ""
            }
            binding.scoreDeltaText.setTextColor(
                ContextCompat.getColor(
                    binding.root.context,
                    when {
                        delta > 0 -> R.color.success
                        delta < 0 -> R.color.danger
                        else -> R.color.on_surface_medium
                    }
                )
            )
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
    }

    class RideDiffCallback : DiffUtil.ItemCallback<RideSession>() {
        override fun areItemsTheSame(old: RideSession, new: RideSession) = old.id == new.id
        override fun areContentsTheSame(old: RideSession, new: RideSession) = old == new
    }
}

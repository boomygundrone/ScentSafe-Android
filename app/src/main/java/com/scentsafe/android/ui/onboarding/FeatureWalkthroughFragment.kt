package com.scentsafe.android.ui.onboarding

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.scentsafe.android.R
import com.scentsafe.android.databinding.FragmentFeatureWalkthroughBinding
import com.scentsafe.android.databinding.ItemWalkthroughPageBinding

class FeatureWalkthroughFragment : Fragment() {

    private var _binding: FragmentFeatureWalkthroughBinding? = null
    private val binding get() = _binding!!

    private val pages = listOf(
        PageData(R.drawable.ic_drive, R.string.walkthrough_drive_title, R.string.walkthrough_drive_desc),
        PageData(R.drawable.ic_buddy, R.string.walkthrough_buddy_title, R.string.walkthrough_buddy_desc),
        PageData(R.drawable.ic_history, R.string.walkthrough_history_title, R.string.walkthrough_history_desc),
        PageData(R.drawable.ic_settings, R.string.walkthrough_insights_title, R.string.walkthrough_insights_desc),
        PageData(R.drawable.ic_drive, R.string.walkthrough_scent_title, R.string.walkthrough_scent_desc)
    )

    private val dotViews by lazy {
        listOf(
            binding.pageIndicator.getChildAt(0),
            binding.pageIndicator.getChildAt(1),
            binding.pageIndicator.getChildAt(2),
            binding.pageIndicator.getChildAt(3),
            binding.pageIndicator.getChildAt(4)
        )
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFeatureWalkthroughBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.viewPager.adapter = WalkthroughAdapter(pages)
        binding.viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                updateDots(position)
                binding.nextButton.text = if (position == pages.size - 1) {
                    getString(R.string.got_it)
                } else {
                    getString(R.string.next)
                }
            }
        })

        binding.nextButton.text = getString(R.string.next)
        binding.nextButton.setOnClickListener {
            if (binding.viewPager.currentItem == pages.size - 1) {
                (activity as? OnboardingActivity)?.skip()
            } else {
                binding.viewPager.setCurrentItem(binding.viewPager.currentItem + 1, true)
            }
        }

        binding.skipButton.setOnClickListener {
            (activity as? OnboardingActivity)?.skip()
        }

        updateDots(0)
    }

    private fun updateDots(position: Int) {
        dotViews.forEachIndexed { index, view ->
            view.setBackgroundResource(
                if (index == position) R.drawable.dot_indicator_active
                else R.drawable.dot_indicator_inactive
            )
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private data class PageData(val iconRes: Int, val titleRes: Int, val descRes: Int)

    private inner class WalkthroughAdapter(
        private val items: List<PageData>
    ) : RecyclerView.Adapter<WalkthroughAdapter.ViewHolder>() {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val binding = ItemWalkthroughPageBinding.inflate(
                LayoutInflater.from(parent.context), parent, false
            )
            return ViewHolder(binding)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = items[position]
            holder.binding.iconImage.setImageResource(item.iconRes)
            holder.binding.titleText.setText(item.titleRes)
            holder.binding.descriptionText.setText(item.descRes)
        }

        override fun getItemCount() = items.size

        inner class ViewHolder(val binding: ItemWalkthroughPageBinding) :
            RecyclerView.ViewHolder(binding.root)
    }
}

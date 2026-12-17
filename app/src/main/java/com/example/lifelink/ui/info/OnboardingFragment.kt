package com.example.lifelink.ui.info

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.example.lifelink.R
import com.example.lifelink.databinding.FragmentOnboardingBinding
import com.example.lifelink.databinding.ItemOnboardingSlideBinding

class OnboardingFragment : Fragment() {

    private var _binding: FragmentOnboardingBinding? = null
    private val binding get() = _binding!!

    private data class Slide(val iconRes: Int, val titleRes: Int, val bodyRes: Int)

    private val slides by lazy {
        listOf(
            Slide(R.drawable.ic_blood_drop, R.string.onboarding_slide1_title, R.string.onboarding_slide1_body),
            Slide(R.drawable.ic_lock, R.string.onboarding_slide2_title, R.string.onboarding_slide2_body),
            Slide(R.drawable.ic_badge_heart, R.string.onboarding_slide3_title, R.string.onboarding_slide3_body)
        )
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentOnboardingBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.viewPagerOnboarding.adapter = object : RecyclerView.Adapter<SlideVH>() {
            override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SlideVH {
                val b = ItemOnboardingSlideBinding.inflate(LayoutInflater.from(parent.context), parent, false)
                return SlideVH(b)
            }

            override fun onBindViewHolder(holder: SlideVH, position: Int) {
                val s = slides[position]
                holder.binding.ivSlideIcon.setImageResource(s.iconRes)
                holder.binding.tvSlideTitle.setText(s.titleRes)
                holder.binding.tvSlideSubtitle.setText(s.bodyRes)
            }

            override fun getItemCount(): Int = slides.size
        }

        updateFooter(0)
        binding.viewPagerOnboarding.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                updateFooter(position)
            }
        })

        binding.btnSkip.setOnClickListener { completeOnboarding() }
        binding.btnGetStarted.setOnClickListener {
            val current = binding.viewPagerOnboarding.currentItem
            if (current < slides.lastIndex) {
                binding.viewPagerOnboarding.currentItem = current + 1
            } else {
                completeOnboarding()
            }
        }
    }

    private fun updateFooter(position: Int) {
        if (_binding == null) return
        binding.tvPageIndicator.text = "${position + 1} / ${slides.size}"
        binding.btnGetStarted.setText(
            if (position == slides.lastIndex) R.string.onboarding_get_started else R.string.onboarding_next
        )
    }

    private fun completeOnboarding() {
        requireContext()
            .getSharedPreferences("lifelink_prefs", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("onboarding_done", true)
            .apply()
        findNavController().navigate(R.id.action_onboardingFragment_to_loginFragment)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private class SlideVH(val binding: ItemOnboardingSlideBinding) : RecyclerView.ViewHolder(binding.root)
}

package com.example.lifelink.ui.info

import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.lifelink.R
import com.example.lifelink.databinding.FragmentDemandInsightsBinding
import com.example.lifelink.repository.FirebaseRepository
import com.example.lifelink.utils.DemandInsightsUtils
import com.example.lifelink.utils.DemandSummary
import com.example.lifelink.utils.ErrorUtils
import com.google.android.material.color.MaterialColors
import com.google.android.material.progressindicator.LinearProgressIndicator
import kotlinx.coroutines.launch

class DemandInsightsFragment : Fragment() {

    private var _binding: FragmentDemandInsightsBinding? = null
    private val binding get() = _binding!!
    private val repository = FirebaseRepository()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDemandInsightsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.btnGoProfile.setOnClickListener { findNavController().navigateUp() }
        binding.btnRetry.setOnClickListener { loadInsights() }
        loadInsights()
    }

    private fun loadInsights() {
        val uid = repository.currentUserId ?: return
        binding.progressBar.visibility = View.VISIBLE
        binding.layoutNoLocation.visibility = View.GONE
        binding.layoutError.visibility = View.GONE
        binding.tvEmpty.visibility = View.GONE
        binding.layoutContent.visibility = View.GONE

        viewLifecycleOwner.lifecycleScope.launch {
            val user = repository.getUserProfile(uid)
            if (_binding == null) return@launch

            if (user == null || (user.latitude == 0.0 && user.longitude == 0.0)) {
                binding.progressBar.visibility = View.GONE
                binding.layoutNoLocation.visibility = View.VISIBLE
                return@launch
            }

            val result = repository.getRecentRequests(200L)
            if (_binding == null) return@launch
            binding.progressBar.visibility = View.GONE

            result.onSuccess { list ->
                val summary = DemandInsightsUtils.compute(
                    requests = list,
                    userLat = user.latitude,
                    userLng = user.longitude,
                    radiusKm = 25
                )
                if (summary.totalRequests == 0) {
                    binding.tvEmpty.visibility = View.VISIBLE
                } else {
                    binding.layoutContent.visibility = View.VISIBLE
                    bindSummary(summary)
                }
            }.onFailure { err ->
                binding.layoutError.visibility = View.VISIBLE
                binding.tvError.text = ErrorUtils.friendlyMessage(err)
            }
        }
    }

    private fun bindSummary(summary: DemandSummary) {
        binding.tvTotalRequests.text = summary.totalRequests.toString()
        binding.tvUrgentShare.text = "${summary.urgentOrCriticalPercent}%"

        val container = binding.layoutGroupBars
        container.removeAllViews()
        val ctx = requireContext()
        val density = resources.displayMetrics.density
        val maxCount = (summary.countsByGroup.values.maxOrNull() ?: 1).coerceAtLeast(1)
        val onSurface = MaterialColors.getColor(
            ctx,
            com.google.android.material.R.attr.colorOnSurface,
            ContextCompat.getColor(ctx, R.color.on_surface_dark)
        )

        summary.countsByGroup.forEach { (group, count) ->
            val row = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = (8 * density).toInt()
                }
            }

            val tvGroup = TextView(ctx).apply {
                text = group
                textSize = 14f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setTextColor(onSurface)
                layoutParams = LinearLayout.LayoutParams((42 * density).toInt(), LinearLayout.LayoutParams.WRAP_CONTENT)
            }

            val bar = LinearProgressIndicator(ctx).apply {
                max = maxCount
                progress = count
                setIndicatorColor(ContextCompat.getColor(ctx, R.color.primary_red))
                trackCornerRadius = (4 * density).toInt()
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = (8 * density).toInt()
                    marginEnd = (10 * density).toInt()
                }
            }

            val tvCount = TextView(ctx).apply {
                text = count.toString()
                textSize = 13f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setTextColor(onSurface)
                gravity = Gravity.END
                layoutParams = LinearLayout.LayoutParams((28 * density).toInt(), LinearLayout.LayoutParams.WRAP_CONTENT)
            }

            row.addView(tvGroup)
            row.addView(bar)
            row.addView(tvCount)
            container.addView(row)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

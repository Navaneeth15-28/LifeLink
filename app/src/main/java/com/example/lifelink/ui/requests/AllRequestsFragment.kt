package com.example.lifelink.ui.requests

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.lifelink.R
import com.example.lifelink.databinding.FragmentAllRequestsBinding
import com.example.lifelink.utils.Constants
import com.example.lifelink.utils.CooldownUtils
import com.example.lifelink.utils.NetworkUtils
import com.google.android.material.chip.Chip
import com.google.android.material.snackbar.Snackbar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AllRequestsFragment : Fragment() {

    private var _binding: FragmentAllRequestsBinding? = null
    private val binding get() = _binding!!
    private val viewModel: RequestsViewModel by viewModels()
    private lateinit var adapter: BloodRequestsAdapter

    private var selectedRadiusKm: Int = 5
    private val dateFormatter = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAllRequestsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRadiusChips()
        setupRecyclerView()

        binding.fabCreateRequest.setOnClickListener {
            findNavController().navigate(R.id.action_allRequestsFragment_to_createRequestFragment)
        }

        binding.btnSetLocation.setOnClickListener {
            findNavController().navigate(R.id.profileFragment)
        }

        binding.swipeRefresh.setColorSchemeResources(R.color.primary_red)
        binding.swipeRefresh.setOnRefreshListener {
            loadRequests()
        }

        viewModel.isLoading.observe(viewLifecycleOwner) { loading ->
            if (!loading) {
                binding.swipeRefresh.isRefreshing = false
            }
            binding.progressBar.visibility =
                if (loading && !binding.swipeRefresh.isRefreshing) View.VISIBLE else View.GONE
        }

        viewModel.currentUser.observe(viewLifecycleOwner) { donor ->
            if (donor != null && !CooldownUtils.isEligible(donor.lastDonationDate, donor.gender)) {
                val nextMillis = CooldownUtils.getNextEligibleDate(donor.lastDonationDate, donor.gender)
                val dateStr = if (nextMillis != null) dateFormatter.format(Date(nextMillis)) else ""
                val daysLeft = CooldownUtils.daysRemaining(donor.lastDonationDate, donor.gender)
                binding.cardCooldownBanner.visibility = View.VISIBLE
                binding.tvCooldownBanner.text = "You can donate again on $dateStr ($daysLeft days left)"
            } else {
                binding.cardCooldownBanner.visibility = View.GONE
            }
        }

        viewModel.isFallbackAllRequests.observe(viewLifecycleOwner) { isFallback ->
            binding.tvTitle.text = if (isFallback) {
                "All Open Blood Requests (none within $selectedRadiusKm km)"
            } else {
                "Nearby Blood Requests"
            }
        }

        viewModel.nearRequests.observe(viewLifecycleOwner) { requests ->
            val donor = viewModel.currentUser.value
            val hasLocation = donor != null && (donor.latitude != 0.0 || donor.longitude != 0.0)

            binding.layoutMissingLocation.visibility =
                if (!hasLocation && donor != null) View.VISIBLE else View.GONE

            if (requests.isNotEmpty()) {
                binding.tvEmpty.visibility = View.GONE
                binding.recyclerViewRequests.visibility = View.VISIBLE
                adapter.updateListWithDistance(requests)
            } else {
                binding.tvEmpty.visibility = View.VISIBLE
                binding.recyclerViewRequests.visibility = View.GONE
            }
        }
    }

    override fun onResume() {
        super.onResume()
        loadRequests()
    }

    private fun loadRequests() {
        if (!NetworkUtils.isOnline(requireContext())) {
            Snackbar.make(binding.root, R.string.error_no_internet_action, Snackbar.LENGTH_LONG)
                .setAction(R.string.retry) { loadRequests() }
                .show()
        }
        viewModel.fetchRequestsNearDonor(selectedRadiusKm)
    }

    private fun setupRadiusChips() {
        binding.chipGroupRadius.removeAllViews()
        Constants.REQUEST_RADII_KM.forEach { radius ->
            val chip = Chip(requireContext()).apply {
                id = View.generateViewId()
                text = "$radius km"
                tag = radius
                isCheckable = true
                isChecked = (radius == 25)
            }
            binding.chipGroupRadius.addView(chip)
        }

        binding.chipGroupRadius.setOnCheckedStateChangeListener { group, checkedIds ->
            val checkedId = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            val chip = group.findViewById<Chip>(checkedId)
            val radius = chip?.tag as? Int
            if (radius != null && radius != selectedRadiusKm) {
                selectedRadiusKm = radius
                viewModel.fetchRequestsNearDonor(selectedRadiusKm)
            }
        }
    }

    private fun setupRecyclerView() {
        adapter = BloodRequestsAdapter(emptyList(), showStatusChip = false, showDistance = true) { request ->
            val args = Bundle().apply {
                putString("requestId", request.requestId)
            }
            findNavController().navigate(R.id.action_allRequestsFragment_to_requestDetailFragment, args)
        }
        binding.recyclerViewRequests.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerViewRequests.adapter = adapter
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

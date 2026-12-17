package com.example.lifelink.ui.donors

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.lifelink.R
import com.example.lifelink.databinding.FragmentDonorListBinding
import com.example.lifelink.location.GeoUtils
import com.example.lifelink.utils.BloodCompatibility
import com.example.lifelink.utils.Constants
import com.example.lifelink.utils.NetworkUtils
import com.google.android.material.snackbar.Snackbar

class DonorListFragment : Fragment() {

    private var _binding: FragmentDonorListBinding? = null
    private val binding get() = _binding!!

    private val viewModel: DonorsViewModel by viewModels()
    private lateinit var adapter: DonorsAdapter

    private var neededBloodGroup: String = "A+"
    private var centerLat: Double = 0.0
    private var centerLng: Double = 0.0
    private var centerName: String = ""
    private var radiusKm: Int = 10

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDonorListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        neededBloodGroup = arguments?.getString("bloodGroup") ?: "A+"
        centerLat = arguments?.getDouble("centerLat") ?: 0.0
        centerLng = arguments?.getDouble("centerLng") ?: 0.0
        centerName = arguments?.getString("centerName") ?: "your location"
        radiusKm = arguments?.getInt("radiusKm") ?: 10

        val compatible = BloodCompatibility.compatibleDonorGroups(neededBloodGroup)
        binding.tvCompatibilityInfo.text =
            "Showing compatible donors: ${compatible.joinToString(", ")}"

        setupRecyclerView()
        updateHeader()

        binding.btnExpandRadius.setOnClickListener {
            val nextRadius = nextRadiusOption(radiusKm)
            if (nextRadius != null) {
                radiusKm = nextRadius
                updateHeader()
                viewModel.searchNearbyDonors(neededBloodGroup, centerLat, centerLng, radiusKm.toDouble())
            }
        }

        binding.btnContactBloodBank.setOnClickListener {
            val args = Bundle().apply {
                putDouble("centerLat", centerLat)
                putDouble("centerLng", centerLng)
                putString("centerName", centerName)
            }
            findNavController().navigate(R.id.action_donorListFragment_to_bloodBanksFragment, args)
        }

        binding.swipeRefresh.setColorSchemeResources(R.color.primary_red)
        binding.swipeRefresh.setOnRefreshListener {
            loadDonors()
        }

        viewModel.isLoading.observe(viewLifecycleOwner) { loading ->
            if (!loading) {
                binding.swipeRefresh.isRefreshing = false
            }
            binding.progressBar.visibility =
                if (loading && !binding.swipeRefresh.isRefreshing) View.VISIBLE else View.GONE
        }

        viewModel.donors.observe(viewLifecycleOwner) { donors ->
            if (donors.isEmpty()) {
                binding.layoutEmpty.visibility = View.VISIBLE
                binding.recyclerViewDonors.visibility = View.GONE
                binding.tvEmpty.text = "No donors within $radiusKm km"

                val nextRadius = nextRadiusOption(radiusKm)
                if (nextRadius != null) {
                    binding.btnExpandRadius.visibility = View.VISIBLE
                    binding.btnExpandRadius.text = "Search $nextRadius km"
                } else {
                    binding.btnExpandRadius.visibility = View.GONE
                }
            } else {
                binding.layoutEmpty.visibility = View.GONE
                binding.recyclerViewDonors.visibility = View.VISIBLE
                adapter.updateList(donors, neededBloodGroup)
            }
        }

        loadDonors()
    }

    private fun loadDonors() {
        if (!NetworkUtils.isOnline(requireContext())) {
            Snackbar.make(binding.root, R.string.error_no_internet_action, Snackbar.LENGTH_LONG)
                .setAction(R.string.retry) { loadDonors() }
                .show()
        }
        viewModel.searchNearbyDonors(neededBloodGroup, centerLat, centerLng, radiusKm.toDouble())
    }

    private fun updateHeader() {
        binding.tvHeader.text = "$neededBloodGroup donors within $radiusKm km of $centerName"
    }

    private fun nextRadiusOption(current: Int): Int? =
        Constants.SEARCH_RADII_KM.firstOrNull { it > current }

    private fun setupRecyclerView() {
        adapter = DonorsAdapter(emptyList(), neededBloodGroup) { item ->
            val args = Bundle().apply {
                putString("donorUid", item.user.uid)
                putString("neededBloodGroup", neededBloodGroup)
                putString("distanceText", "${GeoUtils.formatDistance(item.distanceKm)} away")
            }
            findNavController().navigate(R.id.action_donorListFragment_to_donorDetailFragment, args)
        }
        binding.recyclerViewDonors.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerViewDonors.adapter = adapter
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

package com.example.lifelink.ui.info

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.lifelink.R
import com.example.lifelink.databinding.FragmentBloodBanksBinding
import com.example.lifelink.location.GeoUtils
import com.example.lifelink.location.GeocoderHelper
import com.example.lifelink.location.LocationHelper
import com.example.lifelink.model.BloodBankEntry
import com.example.lifelink.repository.BloodBankProvider
import com.example.lifelink.repository.FirebaseRepository
import kotlinx.coroutines.launch

class BloodBanksFragment : Fragment() {

    private var _binding: FragmentBloodBanksBinding? = null
    private val binding get() = _binding!!

    private val repository = FirebaseRepository()
    private lateinit var adapter: BloodBanksAdapter

    private var allEntries: List<BloodBankEntry> = emptyList()
    private var userDistrict: String = ""
    private var userLat: Double = 0.0
    private var userLng: Double = 0.0
    private var userLocationName: String = ""
    private var selectedType: String = "All"
    private var searchQuery: String = ""

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentBloodBanksBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()

        userLat = arguments?.getDouble("centerLat") ?: 0.0
        userLng = arguments?.getDouble("centerLng") ?: 0.0
        userLocationName = arguments?.getString("centerName").orEmpty()
        updateLocationHeader()

        binding.cardNearbyBloodBanksMaps.setOnClickListener { openNearbyBloodBanksInMaps() }
        binding.cardEraktkosh.setOnClickListener { openEraktKosh() }
        binding.btnEmptyEraktkosh.setOnClickListener { openEraktKosh() }

        binding.etSearchBloodBanks.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                searchQuery = s?.toString()?.trim().orEmpty()
                applyFilters()
            }
        })

        binding.chipGroupType.setOnCheckedStateChangeListener { _, checkedIds ->
            val id = checkedIds.firstOrNull()
            selectedType = when (id) {
                R.id.chipBloodBank -> getString(R.string.filter_blood_bank)
                R.id.chipHospital -> getString(R.string.filter_hospital)
                R.id.chipHelpline -> getString(R.string.filter_helpline)
                else -> getString(R.string.filter_all)
            }
            applyFilters()
        }

        loadData()
    }

    private fun setupRecyclerView() {
        adapter = BloodBanksAdapter(
            entries = emptyList(),
            onCallClicked = { entry ->
                if (entry.phone.isNotEmpty()) {
                    val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${entry.phone}"))
                    startActivity(dial)
                }
            },
            onDirectionsClicked = { entry ->
                val query = Uri.encode("${entry.name}, ${entry.town}")
                val geoUri = Uri.parse("geo:0,0?q=$query")
                val mapIntent = Intent(Intent.ACTION_VIEW, geoUri)
                if (mapIntent.resolveActivity(requireContext().packageManager) != null) {
                    startActivity(mapIntent)
                } else {
                    val webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=$query")
                    startActivity(Intent(Intent.ACTION_VIEW, webUri))
                }
            }
        )
        binding.recyclerViewBloodBanks.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerViewBloodBanks.adapter = adapter
    }

    private fun loadData() {
        binding.progressBar.visibility = View.VISIBLE
        viewLifecycleOwner.lifecycleScope.launch {
            val loaded = BloodBankProvider.loadEntries(requireContext())
            val profile = repository.currentUserId?.let { repository.getUserProfile(it) }

            // If no coordinates were passed from DonorList, try real-time GPS then profile coordinates
            if (userLat == 0.0 && userLng == 0.0) {
                if (LocationHelper.hasLocationPermission(requireContext()) &&
                    LocationHelper.isLocationEnabled(requireContext())
                ) {
                    LocationHelper.getCurrentLocation(requireContext()).onSuccess { loc ->
                        userLat = loc.latitude
                        userLng = loc.longitude
                        val place = GeocoderHelper.reverseGeocode(requireContext(), userLat, userLng)
                        if (place != null) {
                            userLocationName = place.displayName()
                        }
                    }
                }
                if (userLat == 0.0 && userLng == 0.0 && profile != null &&
                    (profile.latitude != 0.0 || profile.longitude != 0.0)
                ) {
                    userLat = profile.latitude
                    userLng = profile.longitude
                    userLocationName = listOf(profile.city, profile.district)
                        .filter { it.isNotEmpty() }
                        .joinToString(", ")
                }
            }

            if (_binding == null) return@launch
            updateLocationHeader()

            userDistrict = profile?.district.orEmpty()
            val hasCoords = userLat != 0.0 || userLng != 0.0
            allEntries = when {
                hasCoords -> loaded.sortedBy { entry ->
                    if (entry.latitude != 0.0 || entry.longitude != 0.0) {
                        GeoUtils.distanceKm(userLat, userLng, entry.latitude, entry.longitude)
                    } else {
                        Double.MAX_VALUE
                    }
                }
                userDistrict.isNotEmpty() ->
                    loaded.sortedByDescending { it.district.equals(userDistrict, ignoreCase = true) }
                else -> loaded
            }

            binding.progressBar.visibility = View.GONE
            applyFilters()
        }
    }

    private fun updateLocationHeader() {
        if (_binding == null) return
        if (userLocationName.isNotEmpty()) {
            binding.tvBloodBanksTitle.text = getString(R.string.blood_banks_near_location, userLocationName)
            binding.tvNearbyMapsTitle.text = getString(R.string.blood_banks_near_location, userLocationName)
        } else {
            binding.tvBloodBanksTitle.text = getString(R.string.blood_banks_title)
            binding.tvNearbyMapsTitle.text = getString(R.string.blood_banks_find_nearby_maps)
        }
    }

    private fun openNearbyBloodBanksInMaps() {
        val hasCoords = userLat != 0.0 || userLng != 0.0
        val geoUri = if (hasCoords) {
            Uri.parse("geo:$userLat,$userLng?q=blood+bank")
        } else {
            Uri.parse("geo:0,0?q=blood+bank+near+me")
        }
        val mapIntent = Intent(Intent.ACTION_VIEW, geoUri)
        if (mapIntent.resolveActivity(requireContext().packageManager) != null) {
            startActivity(mapIntent)
        } else {
            val webUrl = if (hasCoords) {
                "https://www.google.com/maps/search/blood+bank/@$userLat,$userLng,14z"
            } else {
                "https://www.google.com/maps/search/blood+bank+near+me"
            }
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(webUrl)))
        }
    }

    private fun applyFilters() {
        val allLabel = getString(R.string.filter_all)
        val filtered = allEntries.filter { entry ->
            val matchesType = selectedType == allLabel || entry.type.equals(selectedType, ignoreCase = true)
            val matchesSearch = searchQuery.isEmpty() ||
                    entry.name.contains(searchQuery, ignoreCase = true) ||
                    entry.town.contains(searchQuery, ignoreCase = true) ||
                    entry.district.contains(searchQuery, ignoreCase = true)
            matchesType && matchesSearch
        }

        if (filtered.isEmpty()) {
            binding.layoutEmpty.visibility = View.VISIBLE
            binding.recyclerViewBloodBanks.visibility = View.GONE
        } else {
            binding.layoutEmpty.visibility = View.GONE
            binding.recyclerViewBloodBanks.visibility = View.VISIBLE
            adapter.updateList(filtered, userLat, userLng)
        }
    }

    private fun openEraktKosh() {
        val url = getString(R.string.eraktkosh_url)
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(requireContext(), R.string.blood_banks_no_browser, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

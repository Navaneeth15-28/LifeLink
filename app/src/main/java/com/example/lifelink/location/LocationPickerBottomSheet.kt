package com.example.lifelink.location

import android.app.Activity
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.os.bundleOf
import androidx.fragment.app.setFragmentResult
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.lifelink.databinding.BottomSheetLocationPickerBinding
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Production-style Location Picker BottomSheet:
 * - One-tap "Use current location" with in-app Google GPS turn-on dialog
 * - Live debounced search-as-you-type autocomplete (free Android Geocoder)
 * - Recent locations list for 1-tap switching
 */
class LocationPickerBottomSheet : BottomSheetDialogFragment() {

    private var _binding: BottomSheetLocationPickerBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: PlaceSuggestionsAdapter
    private lateinit var permissionRequester: LocationPermissionRequester
    private var searchJob: Job? = null

    private val gpsResolutionLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            fetchGpsLocation()
        } else {
            setGpsLoading(false)
            Toast.makeText(
                requireContext(),
                "GPS is off. Search your area above instead.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        permissionRequester = LocationPermissionRequester(
            fragment = this,
            onGranted = { ensureGpsAndFetch() },
            onDenied = {
                Toast.makeText(
                    requireContext(),
                    "You can search for your town above.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = BottomSheetLocationPickerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val title = arguments?.getString(ARG_TITLE) ?: "Select Location"
        val hint = arguments?.getString(ARG_HINT)
        binding.tvSheetTitle.text = title
        if (!hint.isNullOrEmpty()) {
            binding.tilSearchPlace.hint = hint
        }

        setupRecyclerView()
        showRecentPlaces()

        binding.cardUseCurrentLocation.setOnClickListener {
            permissionRequester.request()
        }

        binding.etSearchPlace.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val query = s?.toString()?.trim().orEmpty()
                searchJob?.cancel()
                if (query.length < 3) {
                    binding.progressSearch.visibility = View.GONE
                    showRecentPlaces()
                    return
                }
                searchJob = viewLifecycleOwner.lifecycleScope.launch {
                    delay(350L) // debounce while user types
                    runLiveSearch(query)
                }
            }
        })
    }

    private fun setupRecyclerView() {
        adapter = PlaceSuggestionsAdapter(emptyList()) { selected ->
            deliverResult(selected)
        }
        binding.recyclerPlaces.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerPlaces.addItemDecoration(
            DividerItemDecoration(requireContext(), DividerItemDecoration.VERTICAL)
        )
        binding.recyclerPlaces.adapter = adapter
    }

    private fun showRecentPlaces() {
        val recent = RecentLocationsStore.getRecent(requireContext())
        binding.tvListSectionTitle.text = "RECENT LOCATIONS"
        if (recent.isEmpty()) {
            binding.tvEmptyResults.visibility = View.VISIBLE
            binding.tvEmptyResults.text = "Type at least 3 letters to search, or tap Use current location."
            adapter.updateList(emptyList())
        } else {
            binding.tvEmptyResults.visibility = View.GONE
            adapter.updateList(recent)
        }
    }

    private fun runLiveSearch(query: String) {
        binding.progressSearch.visibility = View.VISIBLE
        binding.tvEmptyResults.visibility = View.GONE
        binding.tvListSectionTitle.text = "SEARCH RESULTS"

        viewLifecycleOwner.lifecycleScope.launch {
            val results = GeocoderHelper.forwardGeocode(requireContext(), query)
            if (_binding == null) return@launch
            binding.progressSearch.visibility = View.GONE

            if (results.isEmpty()) {
                binding.tvEmptyResults.visibility = View.VISIBLE
                binding.tvEmptyResults.text = "No places found for \"$query\""
                adapter.updateList(emptyList())
            } else {
                binding.tvEmptyResults.visibility = View.GONE
                adapter.updateList(results)
            }
        }
    }

    private fun ensureGpsAndFetch() {
        setGpsLoading(true)
        viewLifecycleOwner.lifecycleScope.launch {
            val resolvable = LocationHelper.checkLocationSettings(requireContext())
            if (_binding == null) return@launch

            if (resolvable != null) {
                try {
                    val intentSenderRequest = IntentSenderRequest.Builder(resolvable.resolution).build()
                    gpsResolutionLauncher.launch(intentSenderRequest)
                } catch (_: Exception) {
                    setGpsLoading(false)
                    LocationHelper.showEnableLocationDialog(requireContext())
                }
            } else {
                fetchGpsLocation()
            }
        }
    }

    private fun fetchGpsLocation() {
        setGpsLoading(true)
        viewLifecycleOwner.lifecycleScope.launch {
            val locResult = LocationHelper.getCurrentLocation(requireContext())
            if (_binding == null) return@launch

            locResult.onSuccess { loc ->
                val place = GeocoderHelper.reverseGeocode(requireContext(), loc.latitude, loc.longitude)
                    ?: PlaceInfo(
                        town = "Current Location",
                        latitude = loc.latitude,
                        longitude = loc.longitude
                    )
                setGpsLoading(false)
                deliverResult(place)
            }.onFailure { err ->
                setGpsLoading(false)
                if (err is LocationServicesDisabledException) {
                    LocationHelper.showEnableLocationDialog(requireContext())
                } else {
                    Toast.makeText(requireContext(), err.message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun setGpsLoading(loading: Boolean) {
        if (_binding == null) return
        binding.progressGps.visibility = if (loading) View.VISIBLE else View.GONE
        binding.cardUseCurrentLocation.isEnabled = !loading
        binding.tvGpsSubtitle.text = if (loading) "Detecting your location..." else "Detect automatically using GPS"
    }

    private fun deliverResult(place: PlaceInfo) {
        RecentLocationsStore.saveRecent(requireContext(), place)
        setFragmentResult(
            RESULT_KEY,
            bundleOf(
                EXTRA_TOWN to place.town,
                EXTRA_DISTRICT to place.district,
                EXTRA_STATE to place.state,
                EXTRA_LAT to place.latitude,
                EXTRA_LNG to place.longitude
            )
        )
        dismiss()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        searchJob?.cancel()
        _binding = null
    }

    companion object {
        const val TAG = "LocationPickerBottomSheet"
        const val RESULT_KEY = "location_picker_result"
        const val EXTRA_TOWN = "town"
        const val EXTRA_DISTRICT = "district"
        const val EXTRA_STATE = "state"
        const val EXTRA_LAT = "lat"
        const val EXTRA_LNG = "lng"

        private const val ARG_TITLE = "arg_title"
        private const val ARG_HINT = "arg_hint"

        fun newInstance(
            title: String = "Select Location",
            hint: String = "Search area, town, or hospital"
        ): LocationPickerBottomSheet {
            return LocationPickerBottomSheet().apply {
                arguments = bundleOf(
                    ARG_TITLE to title,
                    ARG_HINT to hint
                )
            }
        }

        fun extractPlace(bundle: Bundle): PlaceInfo = PlaceInfo(
            town = bundle.getString(EXTRA_TOWN).orEmpty(),
            district = bundle.getString(EXTRA_DISTRICT).orEmpty(),
            state = bundle.getString(EXTRA_STATE).orEmpty(),
            latitude = bundle.getDouble(EXTRA_LAT, 0.0),
            longitude = bundle.getDouble(EXTRA_LNG, 0.0)
        )
    }
}

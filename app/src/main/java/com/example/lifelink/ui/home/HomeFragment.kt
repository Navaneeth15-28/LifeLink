package com.example.lifelink.ui.home

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CompoundButton
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.lifelink.R
import com.example.lifelink.databinding.FragmentHomeBinding
import com.example.lifelink.location.GeocoderHelper
import com.example.lifelink.location.LocationHelper
import com.example.lifelink.location.LocationPickerBottomSheet
import com.example.lifelink.location.PlaceInfo
import com.example.lifelink.utils.Constants
import com.example.lifelink.utils.CooldownUtils
import com.example.lifelink.utils.NetworkUtils
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private val viewModel: HomeViewModel by viewModels()

    private var selectedBloodGroup: String = Constants.BLOOD_GROUPS.first()
    private var selectedRadiusKm: Int = 10
    private var activePlace: PlaceInfo? = null
    private var userManuallyPickedPlace: Boolean = false
    private var lastAttemptedAvailability: Boolean? = null

    private val availabilityListener = CompoundButton.OnCheckedChangeListener { _, isChecked ->
        if (!NetworkUtils.isOnline(requireContext())) {
            setSwitchCheckedSafely(!isChecked)
            toast(getString(R.string.error_no_internet_action))
            return@OnCheckedChangeListener
        }
        lastAttemptedAvailability = isChecked
        viewModel.toggleAvailability(isChecked)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupBloodGroupChips()
        setupRadiusChips()

        // Listen for results from the LocationPickerBottomSheet
        childFragmentManager.setFragmentResultListener(
            LocationPickerBottomSheet.RESULT_KEY,
            viewLifecycleOwner
        ) { _, bundle ->
            val place = LocationPickerBottomSheet.extractPlace(bundle)
            userManuallyPickedPlace = true
            setActivePlace(place)
        }

        binding.cardLocationBar.setOnClickListener {
            openLocationPicker()
        }

        binding.btnCompleteProfile.setOnClickListener {
            findNavController().navigate(R.id.action_homeFragment_to_editProfileFragment)
        }

        binding.btnSearchDonors.setOnClickListener {
            val place = activePlace
            if (place == null || (place.latitude == 0.0 && place.longitude == 0.0)) {
                toast("Select a location first")
                openLocationPicker()
                return@setOnClickListener
            }
            navigateToDonorList(place.latitude, place.longitude, place.displayName().ifEmpty { "Selected area" })
        }

        binding.btnRequestBlood.setOnClickListener {
            findNavController().navigate(R.id.action_homeFragment_to_createRequestFragment)
        }

        binding.cardHomeSummary.setOnClickListener {
            findNavController().navigate(R.id.allRequestsFragment)
        }

        binding.btnNeedBloodNow.setOnClickListener {
            showNeedBloodNowDialog()
        }

        observeViewModel()
        tryAutoDetectIfPermitted()
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadDashboardData()
    }

    private fun openLocationPicker() {
        LocationPickerBottomSheet.newInstance(
            title = "Search Donors Near",
            hint = "Search town, area, or hospital"
        ).show(childFragmentManager, LocationPickerBottomSheet.TAG)
    }

    private fun tryAutoDetectIfPermitted() {
        if (userManuallyPickedPlace) return
        if (!LocationHelper.hasLocationPermission(requireContext())) return
        if (!LocationHelper.isLocationEnabled(requireContext())) return

        viewLifecycleOwner.lifecycleScope.launch {
            val locResult = LocationHelper.getCurrentLocation(requireContext())
            locResult.onSuccess { loc ->
                if (_binding == null || userManuallyPickedPlace) return@onSuccess
                val place = GeocoderHelper.reverseGeocode(requireContext(), loc.latitude, loc.longitude)
                    ?: PlaceInfo(town = "Current Location", latitude = loc.latitude, longitude = loc.longitude)
                setActivePlace(place)
            }
        }
    }

    private fun setActivePlace(place: PlaceInfo) {
        activePlace = place
        binding.tvTopLocation.text = place.displayName().ifEmpty { "Current Location" }
    }

    private fun setupBloodGroupChips() {
        binding.chipGroupBlood.removeAllViews()
        Constants.BLOOD_GROUPS.forEachIndexed { index, group ->
            val chip = Chip(requireContext()).apply {
                id = View.generateViewId()
                text = group
                isCheckable = true
                isChecked = (index == 0)
            }
            binding.chipGroupBlood.addView(chip)
        }

        binding.chipGroupBlood.setOnCheckedStateChangeListener { group, checkedIds ->
            val checkedId = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            val chip = group.findViewById<Chip>(checkedId)
            if (chip != null) {
                selectedBloodGroup = chip.text.toString()
            }
        }
    }

    private fun setupRadiusChips() {
        binding.chipGroupRadius.removeAllViews()
        Constants.SEARCH_RADII_KM.forEach { radius ->
            val chip = Chip(requireContext()).apply {
                id = View.generateViewId()
                text = "$radius km"
                tag = radius
                isCheckable = true
                isChecked = (radius == 10)
            }
            binding.chipGroupRadius.addView(chip)
        }

        binding.chipGroupRadius.setOnCheckedStateChangeListener { group, checkedIds ->
            val checkedId = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            val chip = group.findViewById<Chip>(checkedId)
            val radius = chip?.tag as? Int
            if (radius != null) {
                selectedRadiusKm = radius
            }
        }
    }

    private fun navigateToDonorList(lat: Double, lng: Double, centerName: String) {
        val args = Bundle().apply {
            putString("bloodGroup", selectedBloodGroup)
            putDouble("centerLat", lat)
            putDouble("centerLng", lng)
            putString("centerName", centerName)
            putInt("radiusKm", selectedRadiusKm)
        }
        findNavController().navigate(R.id.action_homeFragment_to_donorListFragment, args)
    }

    private fun setSwitchCheckedSafely(checked: Boolean) {
        binding.switchAvailability.setOnCheckedChangeListener(null)
        binding.switchAvailability.isChecked = checked
        binding.switchAvailability.setOnCheckedChangeListener(availabilityListener)
    }

    private fun observeViewModel() {
        viewModel.isLoading.observe(viewLifecycleOwner) { loading ->
            binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        }

        viewModel.isSavingAvailability.observe(viewLifecycleOwner) { saving ->
            binding.switchAvailability.isEnabled = !saving
        }

        viewModel.profileMissing.observe(viewLifecycleOwner) { missing ->
            binding.cardCompleteProfile.visibility = if (missing) View.VISIBLE else View.GONE
            binding.cardStatus.visibility = if (missing) View.GONE else View.VISIBLE
        }

        viewModel.matchingRequestsCount.observe(viewLifecycleOwner) { count ->
            updateSummaryRequestsText(count)
        }

        viewModel.newlyEarnedBadge.observe(viewLifecycleOwner) { badge ->
            badge ?: return@observe
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.badge_congrats_title)
                .setMessage(getString(R.string.badge_congrats_message, badge.title))
                .setPositiveButton(R.string.ok, null)
                .show()
            viewModel.clearNewlyEarnedBadge()
        }

        viewModel.userProfile.observe(viewLifecycleOwner) { user ->
            if (user != null) {
                val displayName = user.fullName.trim()
                binding.tvWelcome.text = if (displayName.isNotEmpty()) {
                    getString(R.string.home_welcome_name, displayName)
                } else {
                    getString(R.string.home_welcome_default)
                }

                if (activePlace == null && (user.latitude != 0.0 || user.longitude != 0.0)) {
                    setActivePlace(
                        PlaceInfo(
                            town = user.city,
                            district = user.district,
                            state = user.state,
                            latitude = user.latitude,
                            longitude = user.longitude
                        )
                    )
                }

                setSwitchCheckedSafely(user.isAvailable)
                updateSummaryRequestsText(viewModel.matchingRequestsCount.value ?: 0)
            }
        }

        viewModel.isEligible.observe(viewLifecycleOwner) { isEligible ->
            val daysLeft = viewModel.remainingCooldownDays.value ?: 0
            val user = viewModel.userProfile.value
            if (isEligible) {
                binding.tvEligibilityStatus.text = "Status: Eligible to Donate"
                binding.tvCooldownDetails.text = "You are ready to donate blood and save lives!"
                binding.tvSummaryEligibility.text = getString(R.string.home_summary_eligible)
                binding.tvSummaryEligibility.setTextColor(
                    androidx.core.content.ContextCompat.getColor(requireContext(), R.color.status_available_green)
                )

                if (user != null && user.lastDonationDate > 0L) {
                    val prefs = requireContext().getSharedPreferences("lifelink_prefs", Context.MODE_PRIVATE)
                    val shownFor = prefs.getLong("eligible_banner_for_date", -1L)
                    if (shownFor != user.lastDonationDate) {
                        binding.cardEligibleAgain.visibility = View.VISIBLE
                        prefs.edit().putLong("eligible_banner_for_date", user.lastDonationDate).apply()
                    }
                }
            } else {
                binding.cardEligibleAgain.visibility = View.GONE
                binding.tvEligibilityStatus.text = "Status: In Cooldown"
                binding.tvCooldownDetails.text = "You can donate again in $daysLeft days."
                val nextDateMillis = user?.let { CooldownUtils.getNextEligibleDate(it.lastDonationDate, it.gender) }
                if (nextDateMillis != null) {
                    val fmt = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
                    binding.tvSummaryEligibility.text =
                        getString(R.string.home_summary_cooldown_format, fmt.format(Date(nextDateMillis)))
                } else {
                    binding.tvSummaryEligibility.text = "In cooldown ($daysLeft days left)"
                }
                binding.tvSummaryEligibility.setTextColor(
                    androidx.core.content.ContextCompat.getColor(requireContext(), R.color.urgency_urgent_orange)
                )
            }
        }

        viewModel.statusMessage.observe(viewLifecycleOwner) { result ->
            result ?: return@observe
            result.onSuccess { msg ->
                toast(msg)
            }.onFailure { err ->
                lastAttemptedAvailability?.let { attempted ->
                    setSwitchCheckedSafely(!attempted)
                }
                Toast.makeText(requireContext(), err.message ?: "Update failed", Toast.LENGTH_LONG).show()
            }
            lastAttemptedAvailability = null
            viewModel.clearStatusMessage()
        }
    }

    private fun updateSummaryRequestsText(count: Int) {
        val user = viewModel.userProfile.value
        val hasLocation = user != null && (user.latitude != 0.0 || user.longitude != 0.0)
        binding.tvSummaryRequestsCount.text = when {
            !hasLocation -> getString(R.string.home_summary_no_location)
            count > 0 -> getString(R.string.home_summary_matching_format, count, viewModel.summaryRadiusKm)
            else -> getString(R.string.home_summary_no_matching, viewModel.summaryRadiusKm)
        }
    }

    private fun showNeedBloodNowDialog() {
        val groups = Constants.BLOOD_GROUPS.toTypedArray()
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.need_blood_pick_group_title)
            .setItems(groups) { _, which ->
                val chosenGroup = groups[which]
                val user = viewModel.userProfile.value
                val place = activePlace ?: user?.let {
                    if (it.latitude != 0.0 || it.longitude != 0.0) {
                        PlaceInfo(it.city, it.district, it.state, it.latitude, it.longitude)
                    } else null
                }
                val args = Bundle().apply {
                    putString("bloodGroup", chosenGroup)
                    if (place != null) {
                        putString("hospitalTown", place.town)
                        putString("hospitalDistrict", place.district)
                        putString("hospitalState", place.state)
                        putDouble("hospitalLat", place.latitude)
                        putDouble("hospitalLng", place.longitude)
                    }
                }
                findNavController().navigate(R.id.action_homeFragment_to_createRequestFragment, args)
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun toast(msg: String) {
        Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

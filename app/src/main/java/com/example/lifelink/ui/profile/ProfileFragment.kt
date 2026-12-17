package com.example.lifelink.ui.profile

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CompoundButton
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.lifelink.R
import com.example.lifelink.alerts.AlertScheduler
import com.example.lifelink.databinding.FragmentProfileBinding
import com.example.lifelink.location.LocationPickerBottomSheet
import com.example.lifelink.model.User
import com.example.lifelink.utils.Badge
import com.example.lifelink.utils.BadgeUtils
import com.example.lifelink.utils.CooldownUtils
import com.example.lifelink.utils.NetworkUtils
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.CompositeDateValidator
import com.google.android.material.datepicker.DateValidatorPointBackward
import com.google.android.material.datepicker.DateValidatorPointForward
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ProfileViewModel by viewModels()
    private val dateFormatter = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    private var lastAttemptedAvailability: Boolean? = null

    private val availabilityListener = CompoundButton.OnCheckedChangeListener { _, isChecked ->
        if (!NetworkUtils.isOnline(requireContext())) {
            setSwitchCheckedSafely(!isChecked)
            Toast.makeText(requireContext(), getString(R.string.error_no_internet_action), Toast.LENGTH_LONG).show()
            return@OnCheckedChangeListener
        }
        lastAttemptedAvailability = isChecked
        viewModel.toggleAvailability(isChecked)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnEditProfile.setOnClickListener {
            findNavController().navigate(R.id.action_profileFragment_to_editProfileFragment)
        }

        binding.btnCompleteProfile.setOnClickListener {
            findNavController().navigate(R.id.action_profileFragment_to_editProfileFragment)
        }

        childFragmentManager.setFragmentResultListener(
            LocationPickerBottomSheet.RESULT_KEY,
            viewLifecycleOwner
        ) { _, bundle ->
            if (!NetworkUtils.isOnline(requireContext())) {
                Toast.makeText(requireContext(), getString(R.string.error_no_internet_action), Toast.LENGTH_LONG).show()
                return@setFragmentResultListener
            }
            val place = LocationPickerBottomSheet.extractPlace(bundle)
            viewModel.updateLocation(place, share = true)
        }

        binding.btnUpdateLocation.setOnClickListener {
            openLocationPicker()
        }

        binding.btnBannerAddLocation.setOnClickListener {
            openLocationPicker()
        }

        binding.btnPickLastDonation.setOnClickListener {
            showLastDonationDatePicker()
        }

        binding.rowDonationHistory.setOnClickListener {
            findNavController().navigate(R.id.action_profileFragment_to_donationHistoryFragment)
        }

        binding.rowBloodBanks.setOnClickListener {
            findNavController().navigate(R.id.action_profileFragment_to_bloodBanksFragment)
        }

        binding.rowDemandInsights.setOnClickListener {
            findNavController().navigate(R.id.action_profileFragment_to_demandInsightsFragment)
        }

        binding.rowSettings.setOnClickListener {
            findNavController().navigate(R.id.action_profileFragment_to_settingsFragment)
        }

        binding.rowDisclaimer.setOnClickListener {
            findNavController().navigate(R.id.action_profileFragment_to_disclaimerFragment)
        }

        binding.rowAdminReports.setOnClickListener {
            findNavController().navigate(R.id.action_profileFragment_to_adminReportsFragment)
        }

        binding.rowLogout.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Logout")
                .setMessage("Are you sure you want to log out of LifeLink?")
                .setPositiveButton("Logout") { _, _ ->
                    AlertScheduler.cancel(requireContext())
                    viewModel.logout()
                    findNavController().navigate(R.id.action_profileFragment_to_loginFragment)
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        observeViewModel()
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadProfile()
    }

    private fun openLocationPicker() {
        LocationPickerBottomSheet.newInstance(
            title = "Update Your Location",
            hint = "Search your town or area"
        ).show(childFragmentManager, LocationPickerBottomSheet.TAG)
    }

    private fun setSwitchCheckedSafely(checked: Boolean) {
        binding.switchProfileAvailability.setOnCheckedChangeListener(null)
        binding.switchProfileAvailability.isChecked = checked
        binding.switchProfileAvailability.setOnCheckedChangeListener(availabilityListener)
    }

    private fun observeViewModel() {
        viewModel.isLoading.observe(viewLifecycleOwner) { loading ->
            binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        }

        viewModel.isSavingAvailability.observe(viewLifecycleOwner) { saving ->
            binding.switchProfileAvailability.isEnabled = !saving
        }

        viewModel.isAdmin.observe(viewLifecycleOwner) { admin ->
            val vis = if (admin) View.VISIBLE else View.GONE
            binding.dividerAdminReports.visibility = vis
            binding.rowAdminReports.visibility = vis
        }

        viewModel.userProfile.observe(viewLifecycleOwner) { user ->
            if (user == null) {
                binding.layoutMissingProfile.visibility = View.VISIBLE
                binding.cardProfile.visibility = View.GONE
                binding.cardCooldown.visibility = View.GONE
                binding.cardAvailability.visibility = View.GONE
                binding.cardBadges.visibility = View.GONE
                binding.cardAddLocation.visibility = View.GONE
                binding.cardEligibleAgain.visibility = View.GONE
            } else {
                binding.layoutMissingProfile.visibility = View.GONE
                binding.cardProfile.visibility = View.VISIBLE
                binding.cardCooldown.visibility = View.VISIBLE
                binding.cardAvailability.visibility = View.VISIBLE
                binding.cardBadges.visibility = View.VISIBLE
                bindUser(user)
            }
        }

        viewModel.updateResult.observe(viewLifecycleOwner) { result ->
            result ?: return@observe
            result.onSuccess { message ->
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
            }.onFailure { error ->
                lastAttemptedAvailability?.let { attempted ->
                    setSwitchCheckedSafely(!attempted)
                }
                Toast.makeText(
                    requireContext(),
                    error.message ?: "Action failed",
                    Toast.LENGTH_LONG
                ).show()
            }
            lastAttemptedAvailability = null
            viewModel.clearUpdateResult()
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
    }

    private fun bindUser(user: User) {
        binding.tvProfileName.text = user.fullName.ifEmpty { "Donor" }
        binding.tvProfileEmail.text = user.email
        binding.tvProfilePhone.text = if (user.phone.isNotEmpty()) "Phone: ${user.phone}" else "Phone: Not set"
        binding.tvProfileBloodGroup.text = user.bloodGroup.ifEmpty { "-" }

        val ageText = if (user.age > 0) "${user.age} yrs" else "-"
        val genderText = user.gender.ifEmpty { "-" }
        binding.tvProfileAgeGender.text = "$ageText / $genderText"

        binding.tvProfileDonations.text = user.totalDonations.toString()

        val hasLocation = user.latitude != 0.0 || user.longitude != 0.0
        binding.cardAddLocation.visibility = if (!hasLocation) View.VISIBLE else View.GONE

        val locationParts = listOf(user.city, user.district, user.state).filter { it.isNotEmpty() }
        binding.tvProfileLocation.text = if (locationParts.isNotEmpty()) {
            locationParts.joinToString(", ")
        } else {
            "Location not set"
        }

        setSwitchCheckedSafely(user.isAvailable)

        if (user.lastDonationDate <= 0L) {
            binding.tvLastDonationDate.text = "Never donated"
        } else {
            binding.tvLastDonationDate.text = dateFormatter.format(Date(user.lastDonationDate))
        }

        val nextEligibleMillis = CooldownUtils.getNextEligibleDate(user.lastDonationDate, user.gender)
        val isEligible = CooldownUtils.isEligible(user.lastDonationDate, user.gender)

        if (nextEligibleMillis == null || isEligible) {
            binding.tvNextEligibleDate.text = "Eligible now"
            binding.tvCooldownStatus.text = "Eligible to donate"
            binding.tvCooldownStatus.setTextColor(
                ContextCompat.getColor(requireContext(), R.color.status_available_green)
            )

            // One-time banner when a donor with a past donation finishes cooldown
            if (user.lastDonationDate > 0L) {
                val prefs = requireContext().getSharedPreferences("lifelink_prefs", Context.MODE_PRIVATE)
                val shownFor = prefs.getLong("eligible_banner_for_date", -1L)
                if (shownFor != user.lastDonationDate) {
                    binding.cardEligibleAgain.visibility = View.VISIBLE
                    prefs.edit().putLong("eligible_banner_for_date", user.lastDonationDate).apply()
                }
            }
        } else {
            binding.cardEligibleAgain.visibility = View.GONE
            val nextDateStr = dateFormatter.format(Date(nextEligibleMillis))
            val daysLeft = CooldownUtils.daysRemaining(user.lastDonationDate, user.gender)
            binding.tvNextEligibleDate.text = nextDateStr
            binding.tvCooldownStatus.text =
                "In cooldown: $daysLeft days left, you can donate again on $nextDateStr"
            binding.tvCooldownStatus.setTextColor(
                ContextCompat.getColor(requireContext(), R.color.urgency_urgent_orange)
            )
        }

        // Availability subtitle showing effective search visibility
        binding.tvAvailabilitySubtitle.text = when {
            !user.isAvailable -> "Availability is turned off. You are hidden from searches."
            !isEligible && nextEligibleMillis != null ->
                "You will appear in searches again on ${dateFormatter.format(Date(nextEligibleMillis))}"
            !hasLocation || !user.shareLocation ->
                "Add & share your approximate location to appear in nearby searches."
            else -> "You are visible in nearby donor searches."
        }

        bindBadges(user.totalDonations)
    }

    private fun bindBadges(totalDonations: Int) {
        binding.tvBadgesDonationCount.text = getString(R.string.donations_count_format, totalDonations)

        val slots = listOf(binding.badgeSlot0, binding.badgeSlot1, binding.badgeSlot2, binding.badgeSlot3)
        val icons = listOf(binding.ivBadge0, binding.ivBadge1, binding.ivBadge2, binding.ivBadge3)
        val locks = listOf(binding.ivLock0, binding.ivLock1, binding.ivLock2, binding.ivLock3)
        val titles = listOf(binding.tvBadge0, binding.tvBadge1, binding.tvBadge2, binding.tvBadge3)

        val earnedColor = ContextCompat.getColor(requireContext(), R.color.primary_red)
        val lockedColor = ContextCompat.getColor(requireContext(), R.color.status_unavailable_grey)

        BadgeUtils.ALL_BADGES.forEachIndexed { index, badge ->
            val earned = totalDonations >= badge.requiredDonations
            icons[index].setImageResource(badge.iconRes)
            icons[index].setColorFilter(if (earned) earnedColor else lockedColor)
            icons[index].alpha = if (earned) 1.0f else 0.45f
            locks[index].visibility = if (earned) View.GONE else View.VISIBLE
            titles[index].text = badge.title
            titles[index].alpha = if (earned) 1.0f else 0.6f

            slots[index].setOnClickListener {
                showBadgeDialog(badge, earned)
            }
        }

        val next = BadgeUtils.nextBadge(totalDonations)
        if (next == null) {
            binding.progressBadges.max = 100
            binding.progressBadges.progress = 100
            binding.tvBadgeProgress.text = getString(R.string.badge_all_unlocked)
        } else {
            val remaining = BadgeUtils.donationsToNext(totalDonations)
            binding.progressBadges.max = next.requiredDonations
            binding.progressBadges.progress = totalDonations.coerceAtMost(next.requiredDonations)
            binding.tvBadgeProgress.text =
                getString(R.string.badge_progress_format, remaining, next.title)
        }
    }

    private fun showBadgeDialog(badge: Badge, earned: Boolean) {
        val status = getString(if (earned) R.string.badge_status_earned else R.string.badge_status_locked)
        val reqText = getString(R.string.badge_requirement_format, badge.requiredDonations)
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(badge.title)
            .setMessage("${badge.description}\n\n$reqText\n$status")
            .setPositiveButton(R.string.ok, null)
            .show()
    }

    private fun showLastDonationDatePicker() {
        val storedDate = viewModel.userProfile.value?.lastDonationDate ?: 0L
        val currentSelection = storedDate.takeIf { it > 0L }
            ?: MaterialDatePicker.todayInUtcMilliseconds()

        val validators = mutableListOf<CalendarConstraints.DateValidator>(
            DateValidatorPointBackward.now()
        )
        if (storedDate > 0L) {
            validators.add(DateValidatorPointForward.from(storedDate))
        }

        val constraints = CalendarConstraints.Builder()
            .setValidator(CompositeDateValidator.allOf(validators))
            .build()

        val picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText("Select Last Donation Date")
            .setSelection(currentSelection)
            .setCalendarConstraints(constraints)
            .build()

        picker.addOnPositiveButtonClickListener { selectedMillis ->
            if (!NetworkUtils.isOnline(requireContext())) {
                Toast.makeText(requireContext(), getString(R.string.error_no_internet_action), Toast.LENGTH_LONG).show()
                return@addOnPositiveButtonClickListener
            }
            viewModel.updateLastDonationDate(selectedMillis)
        }

        picker.show(parentFragmentManager, "LAST_DONATION_PICKER")
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

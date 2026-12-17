package com.example.lifelink.ui.profile

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.lifelink.R
import com.example.lifelink.databinding.FragmentEditProfileBinding
import com.example.lifelink.location.LocationPickerBottomSheet
import com.example.lifelink.location.PlaceInfo
import com.example.lifelink.model.User
import com.example.lifelink.utils.Constants
import com.example.lifelink.utils.NetworkUtils

class EditProfileFragment : Fragment() {

    private var _binding: FragmentEditProfileBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ProfileViewModel by viewModels()
    private var currentUser: User? = null
    private var resolvedLat: Double = 0.0
    private var resolvedLng: Double = 0.0

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentEditProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupDropdowns()
        viewModel.loadProfile()

        childFragmentManager.setFragmentResultListener(
            LocationPickerBottomSheet.RESULT_KEY,
            viewLifecycleOwner
        ) { _, bundle ->
            val place = LocationPickerBottomSheet.extractPlace(bundle)
            applyPlace(place)
        }

        binding.cardPickLocation.setOnClickListener {
            LocationPickerBottomSheet.newInstance(
                title = "Update Your Location",
                hint = "Search your town, area, or village"
            ).show(childFragmentManager, LocationPickerBottomSheet.TAG)
        }

        viewModel.isLoading.observe(viewLifecycleOwner) { loading ->
            binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
            binding.btnSaveProfile.isEnabled = !loading
        }

        viewModel.userProfile.observe(viewLifecycleOwner) { user ->
            if (user != null && currentUser == null) {
                currentUser = user
                prefillFields(user)
            }
        }

        viewModel.updateResult.observe(viewLifecycleOwner) { result ->
            result ?: return@observe
            result.onSuccess { msg ->
                Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
                viewModel.clearUpdateResult()
                findNavController().navigateUp()
            }.onFailure { error ->
                Toast.makeText(
                    requireContext(),
                    error.message ?: "Failed to update profile",
                    Toast.LENGTH_LONG
                ).show()
                viewModel.clearUpdateResult()
            }
        }

        binding.btnSaveProfile.setOnClickListener {
            saveChanges()
        }
    }

    private fun setupDropdowns() {
        fun adapterOf(items: List<String>) = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            items
        )
        binding.actvBloodGroup.setAdapter(adapterOf(Constants.BLOOD_GROUPS))
        binding.actvGender.setAdapter(adapterOf(Constants.GENDERS))
    }

    private fun prefillFields(user: User) {
        binding.etFullName.setText(user.fullName)
        binding.etPhone.setText(user.phone)
        if (user.age > 0) binding.etAge.setText(user.age.toString())
        binding.actvBloodGroup.setText(user.bloodGroup, false)
        binding.actvGender.setText(user.gender, false)
        binding.etTown.setText(user.city)
        binding.etDistrict.setText(user.district)
        binding.etState.setText(user.state)
        resolvedLat = user.latitude
        resolvedLng = user.longitude
        binding.cbShareLocation.isChecked = user.shareLocation || (user.latitude == 0.0 && user.longitude == 0.0)
        if (user.latitude != 0.0 || user.longitude != 0.0) {
            val savedLabel = listOf(user.city, user.district, user.state).filter { it.isNotEmpty() }.joinToString(", ")
            binding.tvPickLocationLabel.text = savedLabel.ifEmpty { "Location Saved" }
            binding.tvLocationStatus.visibility = View.VISIBLE
            binding.tvLocationStatus.text = "Saved location: $savedLabel"
        }
    }

    private fun applyPlace(place: PlaceInfo) {
        resolvedLat = place.latitude
        resolvedLng = place.longitude
        binding.etTown.setText(place.town)
        binding.etDistrict.setText(place.district)
        binding.etState.setText(place.state)
        binding.tvPickLocationLabel.text = place.displayName().ifEmpty { "Location Selected" }
        binding.tvLocationStatus.visibility = View.VISIBLE
        binding.tvLocationStatus.text = "Location set: ${place.displayName()}"
    }

    private fun saveChanges() {
        if (!NetworkUtils.isOnline(requireContext())) {
            toast(getString(R.string.error_no_internet_action))
            return
        }
        val baseUser = currentUser ?: User()
        val fullName = binding.etFullName.text.toString().trim()
        val phone = binding.etPhone.text.toString().trim()
        val ageText = binding.etAge.text.toString().trim()
        val bloodGroup = binding.actvBloodGroup.text.toString().trim()
        val gender = binding.actvGender.text.toString().trim()
        val town = binding.etTown.text.toString().trim()
        val district = binding.etDistrict.text.toString().trim()
        val state = binding.etState.text.toString().trim()
        val shareLocation = binding.cbShareLocation.isChecked && (resolvedLat != 0.0 || resolvedLng != 0.0)

        if (fullName.length < 3) {
            binding.etFullName.error = "Name must be at least 3 characters"
            binding.etFullName.requestFocus()
            return
        }
        if (!phone.matches(Regex("^[6-9][0-9]{9}$"))) {
            binding.etPhone.error = "Enter a valid 10-digit mobile number starting 6-9"
            binding.etPhone.requestFocus()
            return
        }
        val age = ageText.toIntOrNull()
        if (age == null || age < 18 || age > 65) {
            binding.etAge.error = "Donors must be between 18 and 65 years old"
            binding.etAge.requestFocus()
            return
        }
        if (bloodGroup !in Constants.BLOOD_GROUPS) {
            toast("Please select your blood group from the list")
            return
        }
        if (gender !in Constants.GENDERS) {
            toast("Please select your gender from the list")
            return
        }
        if (town.isEmpty()) {
            binding.etTown.error = "Please enter your town or pick a location"
            binding.etTown.requestFocus()
            return
        }

        val updatedUser = baseUser.copy(
            fullName = fullName,
            phone = phone,
            age = age,
            bloodGroup = bloodGroup,
            gender = gender,
            city = town,
            district = district,
            state = state,
            latitude = resolvedLat,
            longitude = resolvedLng,
            shareLocation = shareLocation
        )
        viewModel.updateProfile(updatedUser)
    }

    private fun toast(message: String) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

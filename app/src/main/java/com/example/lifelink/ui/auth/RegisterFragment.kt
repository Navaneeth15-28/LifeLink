package com.example.lifelink.ui.auth

import android.os.Bundle
import android.util.Patterns
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.lifelink.R
import com.example.lifelink.databinding.FragmentRegisterBinding
import com.example.lifelink.location.LocationPickerBottomSheet
import com.example.lifelink.location.PlaceInfo
import com.example.lifelink.model.User
import com.example.lifelink.utils.Constants

class RegisterFragment : Fragment() {

    private var _binding: FragmentRegisterBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AuthViewModel by viewModels()

    private var resolvedLat: Double = 0.0
    private var resolvedLng: Double = 0.0

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRegisterBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupDropdowns()

        childFragmentManager.setFragmentResultListener(
            LocationPickerBottomSheet.RESULT_KEY,
            viewLifecycleOwner
        ) { _, bundle ->
            val place = LocationPickerBottomSheet.extractPlace(bundle)
            applyPlace(place)
        }

        binding.cardPickLocation.setOnClickListener {
            LocationPickerBottomSheet.newInstance(
                title = "Select Your Location",
                hint = "Search your town, area, or village"
            ).show(childFragmentManager, LocationPickerBottomSheet.TAG)
        }

        binding.btnRegister.setOnClickListener {
            submitRegistration()
        }

        binding.tvLogin.setOnClickListener {
            findNavController().navigateUp()
        }

        viewModel.authState.observe(viewLifecycleOwner) { result ->
            binding.btnRegister.isEnabled = true
            binding.btnRegister.text = "Register"

            result.onSuccess {
                toast("Registration successful! Please verify your email.")
                findNavController().navigate(R.id.action_registerFragment_to_verifyEmailFragment)
            }.onFailure { error ->
                Toast.makeText(
                    requireContext(),
                    error.message ?: "Registration failed",
                    Toast.LENGTH_LONG
                ).show()
            }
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
        binding.tvLocationWarning.visibility = View.GONE
    }

    private fun submitRegistration() {
        val fullName = binding.etFullName.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        val phone = binding.etPhone.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()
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
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.etEmail.error = "Enter a valid email address"
            binding.etEmail.requestFocus()
            return
        }
        if (!phone.matches(Regex("^[6-9][0-9]{9}$"))) {
            binding.etPhone.error = "Enter a valid 10-digit mobile number starting 6-9"
            binding.etPhone.requestFocus()
            return
        }
        if (password.length < 6) {
            binding.etPassword.error = "Password must be at least 6 characters"
            binding.etPassword.requestFocus()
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
        if (!binding.cbAgeOk.isChecked || !binding.cbWeightOk.isChecked || !binding.cbHealthOk.isChecked) {
            toast("Please confirm all eligibility checks to register")
            return
        }

        val newUser = User(
            fullName = fullName,
            email = email,
            phone = phone,
            age = age,
            bloodGroup = bloodGroup,
            gender = gender,
            city = town,
            district = district,
            state = state,
            latitude = resolvedLat,
            longitude = resolvedLng,
            shareLocation = shareLocation,
            isAvailable = true
        )

        binding.btnRegister.isEnabled = false
        binding.btnRegister.text = "Registering..."

        viewModel.register(newUser, password)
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

    private fun toast(message: String) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

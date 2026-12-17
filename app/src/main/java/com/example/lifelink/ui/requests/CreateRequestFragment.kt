package com.example.lifelink.ui.requests

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.lifelink.R
import com.example.lifelink.databinding.FragmentCreateRequestBinding
import com.example.lifelink.location.GeoUtils
import com.example.lifelink.location.LocationPickerBottomSheet
import com.example.lifelink.location.PlaceInfo
import com.example.lifelink.model.BloodRequest
import com.example.lifelink.utils.Constants
import com.example.lifelink.utils.NetworkUtils
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.auth.FirebaseAuth

class CreateRequestFragment : Fragment() {

    private var _binding: FragmentCreateRequestBinding? = null
    private val binding get() = _binding!!
    private val viewModel: RequestsViewModel by viewModels()

    private var resolvedPlace: PlaceInfo? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCreateRequestBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupDropdowns()

        // Prefill hospital location if launched via Home's "Need Blood Now" shortcut
        val preLat = arguments?.getDouble("hospitalLat", 0.0) ?: 0.0
        val preLng = arguments?.getDouble("hospitalLng", 0.0) ?: 0.0
        if (preLat != 0.0 || preLng != 0.0) {
            applyResolvedPlace(
                PlaceInfo(
                    town = arguments?.getString("hospitalTown").orEmpty(),
                    district = arguments?.getString("hospitalDistrict").orEmpty(),
                    state = arguments?.getString("hospitalState").orEmpty(),
                    latitude = preLat,
                    longitude = preLng
                )
            )
        }

        childFragmentManager.setFragmentResultListener(
            LocationPickerBottomSheet.RESULT_KEY,
            viewLifecycleOwner
        ) { _, bundle ->
            val place = LocationPickerBottomSheet.extractPlace(bundle)
            applyResolvedPlace(place)
        }

        binding.cardPickHospitalLocation.setOnClickListener {
            LocationPickerBottomSheet.newInstance(
                title = "Select Hospital Location",
                hint = "Search hospital name or town"
            ).show(childFragmentManager, LocationPickerBottomSheet.TAG)
        }

        binding.btnSubmitRequest.setOnClickListener {
            submitRequest()
        }

        viewModel.isLoading.observe(viewLifecycleOwner) { loading ->
            binding.btnSubmitRequest.isEnabled = !loading
            binding.btnSubmitRequest.text = if (loading) "Posting..." else "Post Emergency Request"
        }

        viewModel.createResult.observe(viewLifecycleOwner) { result ->
            result ?: return@observe
            result.onSuccess { postedRequest ->
                val activity = requireActivity()
                val shareMsg = activity.getString(
                    R.string.share_request_template,
                    postedRequest.bloodGroup,
                    postedRequest.unitsNeeded,
                    postedRequest.urgency,
                    postedRequest.hospitalName,
                    postedRequest.hospitalCity
                )
                val rootView = activity.findViewById<View>(android.R.id.content)
                Snackbar.make(rootView, "Emergency Request Posted!", Snackbar.LENGTH_LONG)
                    .setAction("Share on WhatsApp") {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareMsg)
                        }
                        try {
                            activity.startActivity(Intent.createChooser(sendIntent, "Share blood request"))
                        } catch (_: ActivityNotFoundException) {
                            Toast.makeText(activity, "No app available to share.", Toast.LENGTH_SHORT).show()
                        }
                    }
                    .show()
                viewModel.clearCreateResult()
                findNavController().navigateUp()
            }.onFailure { error ->
                val errorMsg = error.localizedMessage ?: "Failed to post request"
                Toast.makeText(requireContext(), errorMsg, Toast.LENGTH_LONG).show()
                viewModel.clearCreateResult()
            }
        }
    }

    private fun setupDropdowns() {
        fun adapterOf(items: List<String>) = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            items
        )

        binding.actvBloodGroup.setAdapter(adapterOf(Constants.BLOOD_GROUPS))
        arguments?.getString("bloodGroup")?.takeIf { it in Constants.BLOOD_GROUPS }?.let { prefilled ->
            binding.actvBloodGroup.setText(prefilled, false)
        }

        binding.actvUrgency.setAdapter(adapterOf(Constants.URGENCY_LEVELS))
        binding.actvUrgency.setText("Urgent", false)
    }

    private fun applyResolvedPlace(place: PlaceInfo) {
        resolvedPlace = place
        binding.tvResolvedHospitalPlace.text = place.displayName().ifEmpty { "Location Selected" }
        binding.tvResolvedHospitalPlace.setTextColor(
            ContextCompat.getColor(requireContext(), R.color.status_available_green)
        )
    }

    private fun submitRequest() {
        if (FirebaseAuth.getInstance().currentUser?.isEmailVerified != true) {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.verify_email_title)
                .setMessage(R.string.verify_required_message)
                .setPositiveButton(R.string.verify_now) { _, _ ->
                    findNavController().navigate(R.id.action_global_verifyEmailFragment)
                }
                .setNegativeButton(R.string.ok, null)
                .show()
            return
        }

        if (!NetworkUtils.isOnline(requireContext())) {
            toast(getString(R.string.error_no_internet_action))
            return
        }

        val patientName = binding.etPatientName.text.toString().trim()
        val bloodGroup = binding.actvBloodGroup.text.toString().trim()
        val unitsStr = binding.etUnitsNeeded.text.toString().trim()
        val hospitalName = binding.etHospitalName.text.toString().trim()
        val hospitalArea = binding.etHospitalArea.text.toString().trim()
        val contactPhone = binding.etContactPhone.text.toString().trim()
        val urgency = binding.actvUrgency.text.toString().trim()
        val notes = binding.etNotes.text.toString().trim()

        if (patientName.length < 2) {
            binding.etPatientName.error = "Enter patient name"
            binding.etPatientName.requestFocus()
            return
        }
        if (bloodGroup !in Constants.BLOOD_GROUPS) {
            toast("Please select required blood group")
            return
        }
        val units = unitsStr.toIntOrNull()
        if (units == null || units !in 1..10) {
            binding.etUnitsNeeded.error = "Enter units between 1 and 10"
            binding.etUnitsNeeded.requestFocus()
            return
        }
        if (hospitalName.isEmpty()) {
            binding.etHospitalName.error = "Enter hospital name"
            binding.etHospitalName.requestFocus()
            return
        }
        val place = resolvedPlace
        if (place == null || (place.latitude == 0.0 && place.longitude == 0.0)) {
            toast("Please select the hospital location")
            return
        }
        if (!contactPhone.matches(Regex("^[6-9][0-9]{9}$"))) {
            binding.etContactPhone.error = "Enter a valid 10-digit mobile number starting 6-9"
            binding.etContactPhone.requestFocus()
            return
        }
        if (urgency !in Constants.URGENCY_LEVELS) {
            toast("Please select urgency level")
            return
        }

        val request = BloodRequest(
            patientName = patientName,
            bloodGroup = bloodGroup,
            unitsNeeded = units,
            hospitalName = hospitalName,
            hospitalCity = place.town.ifEmpty { place.district },
            hospitalDistrict = place.district,
            hospitalState = place.state,
            hospitalArea = hospitalArea,
            hospitalLatitude = place.latitude,
            hospitalLongitude = place.longitude,
            hospitalGeohash = GeoUtils.geohash(place.latitude, place.longitude),
            contactPhone = contactPhone,
            urgency = urgency,
            status = Constants.STATUS_PENDING,
            notes = notes
        )
        viewModel.createBloodRequest(request)
    }

    private fun toast(msg: String) {
        Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

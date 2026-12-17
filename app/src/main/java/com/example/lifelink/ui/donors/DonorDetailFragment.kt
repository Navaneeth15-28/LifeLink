package com.example.lifelink.ui.donors

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.lifelink.R
import com.example.lifelink.databinding.FragmentDonorDetailBinding
import com.example.lifelink.model.User
import com.example.lifelink.utils.BadgeUtils
import com.example.lifelink.utils.NetworkUtils
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth

class DonorDetailFragment : Fragment() {

    private var _binding: FragmentDonorDetailBinding? = null
    private val binding get() = _binding!!

    private val viewModel: DonorsViewModel by viewModels()

    private var donorUid: String = ""
    private var neededBloodGroup: String = ""
    private var distanceText: String = ""

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDonorDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        donorUid = arguments?.getString("donorUid") ?: ""
        neededBloodGroup = arguments?.getString("neededBloodGroup") ?: ""
        distanceText = arguments?.getString("distanceText") ?: ""

        binding.btnPostRequest.setOnClickListener {
            val groupToPrefill = neededBloodGroup.ifEmpty {
                viewModel.selectedDonor.value?.bloodGroup ?: ""
            }
            val args = Bundle().apply {
                putString("bloodGroup", groupToPrefill)
            }
            findNavController().navigate(R.id.action_donorDetailFragment_to_createRequestFragment, args)
        }

        binding.btnReport.setOnClickListener {
            if (FirebaseAuth.getInstance().currentUser?.isEmailVerified != true) {
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.verify_email_title)
                    .setMessage(R.string.verify_required_message)
                    .setPositiveButton(R.string.verify_now) { _, _ ->
                        findNavController().navigate(R.id.action_global_verifyEmailFragment)
                    }
                    .setNegativeButton(R.string.ok, null)
                    .show()
                return@setOnClickListener
            }
            if (!NetworkUtils.isOnline(requireContext())) {
                Toast.makeText(requireContext(), getString(R.string.error_no_internet_action), Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }
            showReportDialog()
        }

        viewModel.isLoading.observe(viewLifecycleOwner) { loading ->
            binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
            binding.btnReport.isEnabled = !loading
        }

        viewModel.selectedDonor.observe(viewLifecycleOwner) { donor ->
            if (donor == null) {
                binding.cardDonor.visibility = View.GONE
                binding.btnPostRequest.visibility = View.GONE
                binding.btnReport.visibility = View.GONE
                binding.tvEmpty.visibility = View.VISIBLE
            } else {
                binding.cardDonor.visibility = View.VISIBLE
                binding.btnPostRequest.visibility = View.VISIBLE
                binding.btnReport.visibility = View.VISIBLE
                binding.tvEmpty.visibility = View.GONE
                bindDonor(donor)
            }
        }

        viewModel.reportResult.observe(viewLifecycleOwner) { result ->
            result ?: return@observe
            result.onSuccess {
                Toast.makeText(requireContext(), "Report submitted. Thank you.", Toast.LENGTH_SHORT).show()
            }.onFailure { err ->
                Toast.makeText(requireContext(), err.message ?: "Failed to submit report", Toast.LENGTH_LONG).show()
            }
            viewModel.clearReportResult()
        }

        if (donorUid.isNotEmpty()) {
            viewModel.loadDonorDetail(donorUid)
        } else {
            binding.tvEmpty.visibility = View.VISIBLE
            binding.cardDonor.visibility = View.GONE
        }
    }

    private fun bindDonor(donor: User) {
        binding.tvDonorName.text = donor.fullName.ifEmpty { "Donor" }
        binding.tvBloodGroup.text = donor.bloodGroup

        val townAndDist = listOf(donor.city, distanceText)
            .filter { it.isNotEmpty() }
            .joinToString(" • ")
        binding.tvLocation.text = townAndDist.ifEmpty { "Nearby" }

        // Do not expose exact last donation date or donation count on public donor detail
        binding.tvLastDonation.text = "Eligible"

        val topBadge = BadgeUtils.highestBadge(donor.totalDonations)
        if (topBadge != null) {
            binding.tvDonorBadgeChip.visibility = View.VISIBLE
            binding.tvDonorBadgeChip.text = topBadge.title
        } else {
            binding.tvDonorBadgeChip.visibility = View.GONE
        }
    }

    private fun showReportDialog() {
        val reasons = arrayOf("Fake user", "Wrong blood group / location", "Misuse", "Other")
        var selectedReason = reasons[0]

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Report Donor")
            .setSingleChoiceItems(reasons, 0) { _, which ->
                selectedReason = reasons[which]
            }
            .setPositiveButton("Submit") { _, _ ->
                if (donorUid.isNotEmpty()) {
                    viewModel.reportDonor(donorUid, selectedReason)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

package com.example.lifelink.ui.profile

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.lifelink.R
import com.example.lifelink.databinding.FragmentDonationHistoryBinding
import com.example.lifelink.utils.CertificateHelper
import com.example.lifelink.utils.NetworkUtils
import com.google.android.material.snackbar.Snackbar

class DonationHistoryFragment : Fragment() {

    private var _binding: FragmentDonationHistoryBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ProfileViewModel by viewModels()
    private lateinit var adapter: DonationHistoryAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDonationHistoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = DonationHistoryAdapter(emptyList()) { hospitalName, dateMillis ->
            val donorName = viewModel.userProfile.value?.fullName.orEmpty()
            CertificateHelper.shareCertificate(
                requireContext(),
                donorName = donorName,
                hospitalName = hospitalName,
                donationDateMillis = dateMillis
            )
        }
        binding.recyclerViewDonations.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerViewDonations.adapter = adapter

        viewModel.loadProfile()

        viewModel.isLoading.observe(viewLifecycleOwner) { loading ->
            binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        }

        viewModel.donations.observe(viewLifecycleOwner) { list ->
            if (list.isEmpty()) {
                binding.tvEmpty.visibility = View.VISIBLE
                binding.recyclerViewDonations.visibility = View.GONE
            } else {
                binding.tvEmpty.visibility = View.GONE
                binding.recyclerViewDonations.visibility = View.VISIBLE
                adapter.updateList(list)
            }
        }

        loadDonations()
    }

    private fun loadDonations() {
        if (!NetworkUtils.isOnline(requireContext())) {
            Snackbar.make(binding.root, R.string.error_no_internet_action, Snackbar.LENGTH_LONG)
                .setAction(R.string.retry) { loadDonations() }
                .show()
        }
        viewModel.loadMyDonations()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

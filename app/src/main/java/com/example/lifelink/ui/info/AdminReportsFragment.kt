package com.example.lifelink.ui.info

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.lifelink.R
import com.example.lifelink.databinding.FragmentAdminReportsBinding
import com.example.lifelink.model.Report
import com.example.lifelink.repository.FirebaseRepository
import com.example.lifelink.utils.ErrorUtils
import com.example.lifelink.utils.NetworkUtils
import kotlinx.coroutines.launch

class AdminReportsFragment : Fragment() {

    private var _binding: FragmentAdminReportsBinding? = null
    private val binding get() = _binding!!

    private val repository = FirebaseRepository()
    private lateinit var adapter: AdminReportsAdapter
    private var allReports: List<Report> = emptyList()
    private var selectedStatus: String = "Open"

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminReportsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = AdminReportsAdapter(
            items = emptyList(),
            onViewTarget = { report -> openTarget(report) },
            onMarkReviewed = { report -> markReviewed(report) }
        )
        binding.recyclerViewReports.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerViewReports.adapter = adapter

        binding.chipGroupStatus.setOnCheckedStateChangeListener { _, checkedIds ->
            selectedStatus = if (checkedIds.firstOrNull() == R.id.chipReviewed) "Reviewed" else "Open"
            applyFilter()
        }

        binding.btnRetry.setOnClickListener { loadReports() }
        loadReports()
    }

    private fun loadReports() {
        binding.progressBar.visibility = View.VISIBLE
        binding.layoutError.visibility = View.GONE
        binding.tvEmpty.visibility = View.GONE

        viewLifecycleOwner.lifecycleScope.launch {
            val result = repository.getReports()
            if (_binding == null) return@launch
            binding.progressBar.visibility = View.GONE

            result.onSuccess { list ->
                allReports = list
                applyFilter()
            }.onFailure { err ->
                binding.recyclerViewReports.visibility = View.GONE
                binding.layoutError.visibility = View.VISIBLE
                binding.tvError.text = ErrorUtils.friendlyMessage(err)
            }
        }
    }

    private fun applyFilter() {
        val filtered = allReports.filter {
            it.status.ifEmpty { "Open" }.equals(selectedStatus, ignoreCase = true)
        }
        if (filtered.isEmpty()) {
            binding.tvEmpty.visibility = View.VISIBLE
            binding.recyclerViewReports.visibility = View.GONE
        } else {
            binding.tvEmpty.visibility = View.GONE
            binding.recyclerViewReports.visibility = View.VISIBLE
            adapter.updateList(filtered)
        }
    }

    private fun openTarget(report: Report) {
        if (report.targetId.isEmpty()) {
            Toast.makeText(requireContext(), R.string.admin_report_missing_target, Toast.LENGTH_SHORT).show()
            return
        }
        if (report.targetType.equals("donor", ignoreCase = true)) {
            val args = Bundle().apply { putString("donorUid", report.targetId) }
            findNavController().navigate(R.id.action_adminReportsFragment_to_donorDetailFragment, args)
        } else {
            val args = Bundle().apply { putString("requestId", report.targetId) }
            findNavController().navigate(R.id.action_adminReportsFragment_to_requestDetailFragment, args)
        }
    }

    private fun markReviewed(report: Report) {
        if (!NetworkUtils.isOnline(requireContext())) {
            Toast.makeText(requireContext(), R.string.error_no_internet_action, Toast.LENGTH_LONG).show()
            return
        }
        binding.progressBar.visibility = View.VISIBLE
        viewLifecycleOwner.lifecycleScope.launch {
            val result = repository.markReportReviewed(report.reportId)
            if (_binding == null) return@launch
            binding.progressBar.visibility = View.GONE

            result.onSuccess {
                Toast.makeText(requireContext(), R.string.admin_report_marked_reviewed, Toast.LENGTH_SHORT).show()
                loadReports()
            }.onFailure { err ->
                Toast.makeText(requireContext(), ErrorUtils.friendlyMessage(err), Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

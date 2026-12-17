package com.example.lifelink.ui.requests

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.lifelink.R
import com.example.lifelink.databinding.FragmentMyRequestsBinding
import com.example.lifelink.utils.NetworkUtils
import com.google.android.material.snackbar.Snackbar

class MyRequestsFragment : Fragment() {

    private var _binding: FragmentMyRequestsBinding? = null
    private val binding get() = _binding!!
    private val viewModel: RequestsViewModel by viewModels()
    private lateinit var adapter: BloodRequestsAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMyRequestsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()

        binding.fabCreateRequest.setOnClickListener {
            findNavController().navigate(R.id.action_myRequestsFragment_to_createRequestFragment)
        }

        binding.swipeRefresh.setColorSchemeResources(R.color.primary_red)
        binding.swipeRefresh.setOnRefreshListener {
            loadRequests()
        }

        viewModel.isLoading.observe(viewLifecycleOwner) { loading ->
            if (!loading) {
                binding.swipeRefresh.isRefreshing = false
            }
            binding.progressBar.visibility =
                if (loading && !binding.swipeRefresh.isRefreshing) View.VISIBLE else View.GONE
        }

        viewModel.myRequests.observe(viewLifecycleOwner) { requests ->
            if (requests.isNotEmpty()) {
                binding.tvEmpty.visibility = View.GONE
                binding.recyclerViewMyRequests.visibility = View.VISIBLE
                adapter.updateRequests(requests)
            } else {
                binding.tvEmpty.visibility = View.VISIBLE
                binding.recyclerViewMyRequests.visibility = View.GONE
            }
        }
    }

    override fun onResume() {
        super.onResume()
        loadRequests()
    }

    private fun loadRequests() {
        if (!NetworkUtils.isOnline(requireContext())) {
            Snackbar.make(binding.root, R.string.error_no_internet_action, Snackbar.LENGTH_LONG)
                .setAction(R.string.retry) { loadRequests() }
                .show()
        }
        viewModel.fetchMyRequests()
    }

    private fun setupRecyclerView() {
        adapter = BloodRequestsAdapter(emptyList(), showStatusChip = true, showDistance = false) { request ->
            val args = Bundle().apply {
                putString("requestId", request.requestId)
            }
            findNavController().navigate(R.id.action_myRequestsFragment_to_requestDetailFragment, args)
        }
        binding.recyclerViewMyRequests.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerViewMyRequests.adapter = adapter
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

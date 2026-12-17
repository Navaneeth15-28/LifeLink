package com.example.lifelink.ui.donors

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lifelink.model.User
import com.example.lifelink.repository.DonorResult
import com.example.lifelink.repository.FirebaseRepository
import com.example.lifelink.utils.ErrorUtils
import kotlinx.coroutines.launch

class DonorsViewModel : ViewModel() {

    private val repository = FirebaseRepository()

    private val _donors = MutableLiveData<List<DonorResult>>()
    val donors: LiveData<List<DonorResult>> get() = _donors

    private val _selectedDonor = MutableLiveData<User?>()
    val selectedDonor: LiveData<User?> get() = _selectedDonor

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> get() = _isLoading

    private val _reportResult = MutableLiveData<Result<Boolean>?>()
    val reportResult: LiveData<Result<Boolean>?> get() = _reportResult

    fun searchNearbyDonors(
        neededGroup: String,
        centerLat: Double,
        centerLng: Double,
        radiusKm: Double
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            _donors.value = repository.searchNearbyDonors(neededGroup, centerLat, centerLng, radiusKm)
            _isLoading.value = false
        }
    }

    fun loadDonorDetail(uid: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _selectedDonor.value = repository.getUserProfile(uid)
            _isLoading.value = false
        }
    }

    fun reportDonor(donorUid: String, reason: String, note: String = "") {
        viewModelScope.launch {
            val result = repository.report("user", donorUid, reason, note)
            if (result.isSuccess) {
                _reportResult.value = result
            } else {
                val friendly = ErrorUtils.logAndFriendly(
                    "reportDonor",
                    result.exceptionOrNull() ?: Exception("Failed to submit report")
                )
                _reportResult.value = Result.failure(Exception(friendly))
            }
        }
    }

    fun clearReportResult() {
        _reportResult.value = null
    }
}
